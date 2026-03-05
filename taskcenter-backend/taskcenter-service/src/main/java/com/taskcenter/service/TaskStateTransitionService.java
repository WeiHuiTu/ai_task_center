package com.taskcenter.service;

import com.taskcenter.common.exception.BusinessException;
import com.taskcenter.domain.enums.TaskStatus;
import com.taskcenter.domain.model.Task;
import com.taskcenter.domain.model.TaskLog;
import com.taskcenter.domain.repository.TaskLogRepository;
import com.taskcenter.domain.repository.TaskRepository;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.Map;

/**
 * 任务状态流转服务
 *
 * 注意：所有方法必须使用业务 ID（taskId），禁止使用 Neo4j 内部 ID
 */
@Slf4j
@Service
public class TaskStateTransitionService {

    private final TaskRepository taskRepository;
    private final TaskLogRepository taskLogRepository;

    public TaskStateTransitionService(TaskRepository taskRepository, TaskLogRepository taskLogRepository) {
        this.taskRepository = taskRepository;
        this.taskLogRepository = taskLogRepository;
    }

    /**
     * 执行状态转换
     *
     * @param taskId        任务业务 ID
     * @param newStatus      新状态
     * @param operatorId     操作人业务 ID
     * @param operatorName   操作人姓名
     */
    public Task transition(String taskId, TaskStatus newStatus, String operatorId, String operatorName) {
        // 使用业务 ID 查询任务
        Task task = taskRepository.findByTaskId(taskId)
                .orElseThrow(() -> new BusinessException("任务不存在: " + taskId));

        TaskStatus oldStatus = task.getStatus();

        // 检查状态转换是否合法
        if (!TaskStatus.canTransition(oldStatus, newStatus)) {
            throw new BusinessException(String.format("不允许从状态 %s 转换到 %s",
                    oldStatus.getDescription(), newStatus.getDescription()));
        }

        // 记录变更前的状态
        Map<String, Object> changes = new HashMap<>();
        changes.put("oldStatus", oldStatus);
        changes.put("newStatus", newStatus);

        // 更新状态
        task.setStatus(newStatus);
        task.setUpdatedAt(LocalDateTime.now());

        // 根据状态设置实际时间
        if (newStatus == TaskStatus.IN_PROGRESS && task.getActualStartDate() == null) {
            task.setActualStartDate(LocalDateTime.now());
        } else if (newStatus == TaskStatus.COMPLETED) {
            task.setActualEndDate(LocalDateTime.now());
            task.setProgressPercentage(100);
        }

        // 保存任务
        Task savedTask = taskRepository.save(task);

        // 记录操作日志
        logOperation(task, operatorId, operatorName, com.taskcenter.domain.enums.LogAction.UPDATE_STATUS,
                String.format("状态从 %s 变更为 %s", oldStatus.getDescription(), newStatus.getDescription()),
                changes);

        log.info("任务 {} 状态从 {} 转换到 {}", task.getTaskCode(), oldStatus, newStatus);

        return savedTask;
    }

    /**
     * 检查状态转换是否合法
     */
    public boolean canTransition(String taskId, TaskStatus newStatus) {
        return taskRepository.findByTaskId(taskId)
                .map(task -> TaskStatus.canTransition(task.getStatus(), newStatus))
                .orElse(false);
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
