package com.taskcenter.service;

import com.taskcenter.common.exception.BusinessException;
import com.taskcenter.domain.enums.ExecutionMode;
import com.taskcenter.domain.enums.TaskStatus;
import com.taskcenter.domain.model.Task;
import com.taskcenter.domain.model.TaskLog;
import com.taskcenter.domain.model.User;
import com.taskcenter.domain.repository.TaskRepository;
import com.taskcenter.domain.repository.TaskLogRepository;
import com.taskcenter.domain.repository.UserRepository;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 任务分配服务
 *
 * 注意：所有方法必须使用业务 ID（taskId/userId），禁止使用 Neo4j 内部 ID
 */
@Slf4j
@Service
public class TaskAssignmentService {

    private final TaskRepository taskRepository;
    private final UserRepository userRepository;
    private final TaskLogRepository taskLogRepository;
    private final TaskStateTransitionService stateTransitionService;

    public TaskAssignmentService(TaskRepository taskRepository,
                                  UserRepository userRepository,
                                  TaskLogRepository taskLogRepository,
                                  TaskStateTransitionService stateTransitionService) {
        this.taskRepository = taskRepository;
        this.userRepository = userRepository;
        this.taskLogRepository = taskLogRepository;
        this.stateTransitionService = stateTransitionService;
    }

    /**
     * 分配任务给工人
     *
     * @param taskId     任务业务 ID
     * @param workerId   工人业务 ID
     * @param agentId    中介业务 ID
     * @param agentName  中介姓名
     */
    public Task assignTask(String taskId, String workerId, String agentId, String agentName) {
        // 使用业务 ID 查询任务
        Task task = taskRepository.findByTaskId(taskId)
                .orElseThrow(() -> new BusinessException("任务不存在: " + taskId));

        // 检查状态
        if (task.getStatus() != TaskStatus.PENDING && task.getStatus() != TaskStatus.READY_TO_ASSIGN) {
            throw new BusinessException("任务状态不允许分配，当前状态: " + task.getStatus().getDescription());
        }

        // 验证工人存在
        User worker = userRepository.findByUserId(workerId)
                .orElseThrow(() -> new BusinessException("工人不存在: " + workerId));

        if (worker.getRole() != com.taskcenter.domain.enums.UserRole.Worker) {
            throw new BusinessException("用户不是工人角色: " + workerId);
        }

        // 如果有父任务，检查执行模式
        if (task.getParentId() != null) {
            Task parentTask = taskRepository.findByTaskId(task.getParentId())
                    .orElseThrow(() -> new BusinessException("父任务不存在"));

            if (parentTask.getExecutionMode() == ExecutionMode.SERIAL) {
                checkSerialModePredecessors(task, parentTask);
            }
        }

        // 记录变更前的值
        String oldAssignee = task.getCurrentAssignee();
        TaskStatus oldStatus = task.getStatus();

        // 转换状态为进行中（先转换状态）
        task = stateTransitionService.transition(taskId, TaskStatus.IN_PROGRESS, agentId, agentName);

        // 状态转换后重新设置执行人
        task.setAssignedBy(agentId);
        task.setCurrentAssignee(workerId);
        task.setUpdatedAt(LocalDateTime.now());

        // 保存任务
        task = taskRepository.save(task);

        // 记录操作日志
        Map<String, Object> changes = new HashMap<>();
        changes.put("oldAssignee", oldAssignee);
        changes.put("newAssignee", worker.getUsername());
        changes.put("oldStatus", oldStatus);
        changes.put("newStatus", task.getStatus());

        logOperation(task, agentId, agentName,
                com.taskcenter.domain.enums.LogAction.ASSIGN,
                String.format("将任务分配给工人: %s", worker.getUsername()),
                changes);

        log.info("任务 {} 已分配给工人 {}", task.getTaskCode(), worker.getUsername());

        return task;
    }

    /**
     * 检查串行模式下的前序任务
     */
    private void checkSerialModePredecessors(Task task, Task parentTask) {
        // 使用业务 ID 查询子任务
        List<Task> siblings = taskRepository.findByParentId(parentTask.getTaskId());

        // 获取当前任务在子任务列表中的位置
        int currentIndex = -1;
        for (int i = 0; i < siblings.size(); i++) {
            if (siblings.get(i).getTaskId().equals(task.getTaskId())) {
                currentIndex = i;
                break;
            }
        }

        if (currentIndex <= 0) {
            // 第一个子任务，不需要检查前序任务
            return;
        }

        // 检查前一个任务是否完成
        Task previousTask = siblings.get(currentIndex - 1);
        if (previousTask.getStatus() != TaskStatus.COMPLETED) {
            throw new BusinessException("串行模式下，前序任务 " + previousTask.getTaskCode() +
                    " 必须先完成。当前状态: " + previousTask.getStatus().getDescription());
        }
    }

    /**
     * 批量分配任务
     */
    public void batchAssignTasks(String parentTaskId, java.util.Map<String, String> taskWorkerMap,
                                  String agentId, String agentName) {
        for (Map.Entry<String, String> entry : taskWorkerMap.entrySet()) {
            String taskId = entry.getKey();
            String workerId = entry.getValue();

            try {
                assignTask(taskId, workerId, agentId, agentName);
            } catch (Exception e) {
                log.error("批量分配失败: taskId={}, workerId={}, error={}", taskId, workerId, e.getMessage());
                throw e;
            }
        }
    }

    /**
     * 记录操作日志（使用业务 ID）
     */
    private void logOperation(Task task, String operatorId, String operatorName,
                              com.taskcenter.domain.enums.LogAction action,
                              String description, Map<String, Object> changes) {
        TaskLog log = TaskLog.builder()
                .taskId(task.getTaskId())                  // 使用业务 ID
                .taskCode(task.getTaskCode())
                .operatorId(operatorId)
                .operatorName(operatorName)
                .action(action)
                .actionDescription(description)
                .setChangesFromMap(changes)
                .createdAt(LocalDateTime.now())
                .build();

        taskLogRepository.save(log);
    }
}
