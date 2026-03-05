package com.taskcenter.service;

import com.taskcenter.common.exception.BusinessException;
import com.taskcenter.domain.model.Task;
import com.taskcenter.domain.model.Task.TransferRecord;
import com.taskcenter.domain.model.TaskLog;
import com.taskcenter.domain.model.User;
import com.taskcenter.domain.repository.TaskRepository;
import com.taskcenter.domain.repository.TaskLogRepository;
import com.taskcenter.domain.repository.UserRepository;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.Map;

/**
 * 任务交接服务
 *
 * 注意：所有方法必须使用业务 ID（taskId/userId），禁止使用 Neo4j 内部 ID
 */
@Slf4j
@Service
public class TaskTransferService {

    private final TaskRepository taskRepository;
    private final UserRepository userRepository;
    private final TaskLogRepository taskLogRepository;

    public TaskTransferService(TaskRepository taskRepository,
                                UserRepository userRepository,
                                TaskLogRepository taskLogRepository) {
        this.taskRepository = taskRepository;
        this.userRepository = userRepository;
        this.taskLogRepository = taskLogRepository;
    }

    /**
     * 中介直接交接任务
     *
     * @param taskId        任务业务 ID
     * @param toWorkerId    新工人业务 ID
     * @param reason        交接原因
     * @param resetProgress 是否重置进度
     * @param agentId       中介业务 ID
     * @param agentName     中介姓名
     */
    public Task transferTask(String taskId, String toWorkerId, String reason,
                              boolean resetProgress, String agentId, String agentName) {
        // 使用业务 ID 查询任务
        Task task = taskRepository.findByTaskId(taskId)
                .orElseThrow(() -> new BusinessException("任务不存在: " + taskId));

        // 检查任务状态
        if (task.getStatus().isTerminal()) {
            throw new BusinessException("任务已结束，无法交接。当前状态: " + task.getStatus().getDescription());
        }

        // 检查当前执行人
        if (task.getCurrentAssignee() == null) {
            throw new BusinessException("任务未分配，无法交接");
        }

        // 验证新工人存在
        User newWorker = userRepository.findByUserId(toWorkerId)
                .orElseThrow(() -> new BusinessException("新工人不存在: " + toWorkerId));

        if (newWorker.getRole() != com.taskcenter.domain.enums.UserRole.Worker) {
            throw new BusinessException("用户不是工人角色: " + toWorkerId);
        }

        // 获取原工人信息
        String fromWorkerId = task.getCurrentAssignee();
        User fromWorker = userRepository.findByUserId(fromWorkerId)
                .orElseThrow(() -> new BusinessException("原工人不存在: " + fromWorkerId));

        // 记录交接前的状态
        String oldAssignee = fromWorker.getUsername();
        int oldProgress = task.getProgressPercentage();

        // 创建交接记录
        TransferRecord record = TransferRecord.builder()
                .fromUserId(fromWorkerId)
                .fromUserName(fromWorker.getUsername())
                .toUserId(toWorkerId)
                .toUserName(newWorker.getUsername())
                .reason(reason)
                .transferTime(LocalDateTime.now())
                .operatorId(agentId)
                .operatorName(agentName)
                .build();

        task.getTransferHistory().add(record);

        // 更新执行人
        task.setCurrentAssignee(toWorkerId);
        task.setUpdatedAt(LocalDateTime.now());

        // 可选：重置进度
        if (resetProgress) {
            task.setProgressPercentage(0);
        }

        // 保存任务
        Task savedTask = taskRepository.save(task);

        // 记录操作日志
        Map<String, Object> changes = new HashMap<>();
        changes.put("fromWorker", oldAssignee);
        changes.put("toWorker", newWorker.getUsername());
        changes.put("oldProgress", oldProgress);
        changes.put("newProgress", savedTask.getProgressPercentage());
        changes.put("resetProgress", resetProgress);
        changes.put("reason", reason);

        logOperation(task, agentId, agentName,
                com.taskcenter.domain.enums.LogAction.TRANSFER,
                String.format("将任务从 %s 交接给 %s，原因: %s",
                        oldAssignee, newWorker.getUsername(), reason),
                changes);

        log.info("任务 {} 已从 {} 交接给 {}", task.getTaskCode(), oldAssignee, newWorker.getUsername());

        return savedTask;
    }

    /**
     * 工人申请交接（需要中介审批）
     *
     * @param taskId     任务业务 ID
     * @param toWorkerId 目标工人业务 ID
     * @param reason     申请原因
     * @param workerId   申请人业务 ID
     */
    public void requestTransfer(String taskId, String toWorkerId, String reason, String workerId) {
        // 暂时简化处理，直接创建交接记录
        // 实际应用中应该创建审批流程
        Task task = taskRepository.findByTaskId(taskId)
                .orElseThrow(() -> new BusinessException("任务不存在: " + taskId));

        if (!task.getCurrentAssignee().equals(workerId)) {
            throw new BusinessException("只有当前执行人才能申请交接");
        }

        // TODO: 创建审批申请记录
        log.info("工人 {} 申请将任务 {} 交接给 {}，原因: {}", workerId, taskId, toWorkerId, reason);
    }

    /**
     * 查询任务交接历史
     */
    public java.util.List<TransferRecord> getTransferHistory(String taskId) {
        Task task = taskRepository.findByTaskId(taskId)
                .orElseThrow(() -> new BusinessException("任务不存在: " + taskId));

        return task.getTransferHistory();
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
