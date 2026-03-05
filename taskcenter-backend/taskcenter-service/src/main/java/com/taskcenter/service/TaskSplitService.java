package com.taskcenter.service;

import com.taskcenter.common.exception.BusinessException;
import com.taskcenter.common.util.IdGenerator;
import com.taskcenter.domain.enums.ExecutionMode;
import com.taskcenter.domain.enums.TaskStatus;
import com.taskcenter.domain.model.Task;
import com.taskcenter.domain.model.TaskLog;
import com.taskcenter.domain.repository.TaskRepository;
import com.taskcenter.domain.repository.TaskLogRepository;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.neo4j.core.Neo4jClient;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 任务拆解服务
 *
 * 注意：所有方法必须使用业务 ID（taskId），禁止使用 Neo4j 内部 ID
 */
@Slf4j
@Service
public class TaskSplitService {

    private final TaskRepository taskRepository;
    private final TaskLogRepository taskLogRepository;
    private final Neo4jClient neo4jClient;

    public TaskSplitService(TaskRepository taskRepository, TaskLogRepository taskLogRepository,
                           Neo4jClient neo4jClient) {
        this.taskRepository = taskRepository;
        this.taskLogRepository = taskLogRepository;
        this.neo4jClient = neo4jClient;
    }

    /**
     * 拆解任务
     *
     * @param parentTaskId    父任务业务 ID
     * @param subTaskDefs     子任务定义列表
     * @param executionMode   执行模式（并行/串行）
     * @param operatorId      操作人业务 ID
     * @param operatorName    操作人姓名
     * @param splitMode       拆解模式（sibling-兄弟任务, hierarchical-层级任务）
     * @return 创建的子任务列表
     */
    @Transactional
    public List<Task> splitTask(String parentTaskId, List<SubTaskDefinition> subTaskDefs,
                                 ExecutionMode executionMode, String operatorId, String operatorName, String splitMode) {
        // 使用业务 ID 查询父任务
        Task parentTask = taskRepository.findByTaskId(parentTaskId)
                .orElseThrow(() -> new BusinessException("父任务不存在: " + parentTaskId));

        // 检查父任务状态 - 只要未完成就可以拆解
        if (parentTask.getStatus() == TaskStatus.COMPLETED) {
            throw new BusinessException("已完成的任务不能拆解，当前状态: " + parentTask.getStatus().getDescription());
        }

        if (parentTask.getStatus() == TaskStatus.CANCELLED) {
            throw new BusinessException("已取消的任务不能拆解，当前状态: " + parentTask.getStatus().getDescription());
        }

        // 根任务不允许创建兄弟任务
        if ("sibling".equals(splitMode) && parentTask.getParentId() == null) {
            throw new BusinessException("根任务（顶级任务）不允许创建兄弟任务，只能创建子任务。请选择「拆分子任务」模式。");
        }

        List<Task> subTasks = new ArrayList<>();

        // 根据拆解模式确定父任务ID
        // sibling: 新任务是当前任务的兄弟任务，所以父任务是当前任务的父任务
        // hierarchical: 新任务是当前任务的子任务，所以父任务是当前任务
        String actualParentTaskId = "sibling".equals(splitMode)
            ? parentTask.getParentId()  // 兄弟任务：使用祖父任务作为父任务
            : parentTaskId;             // 子任务：使用当前任务作为父任务

        log.info("拆解模式: {}, 原父任务: {}, 实际父任务: {}", splitMode, parentTaskId, actualParentTaskId);

        // 创建子任务
        for (SubTaskDefinition def : subTaskDefs) {
            // 生成业务 ID（雪花算法）
            String taskId = IdGenerator.generateIdAsString();
            String taskCode = IdGenerator.generateTaskCode();

            Task subTask = Task.builder()
                    .taskId(taskId)                          // 业务主键（雪花算法）
                    .parentId(actualParentTaskId)             // 使用实际的父任务ID
                    .taskCode(taskCode)
                    .title(def.getTitle())
                    .description(def.getDescription())
                    .createdBy(parentTask.getCreatedBy())
                    .executionMode(executionMode)
                    .status(TaskStatus.PENDING)
                    .progressPercentage(0)
                    .completedChildCount(0)
                    .totalChildCount(0)
                    .transferHistory(new ArrayList<>())
                    .progressHistory(new ArrayList<>())
                    .createdAt(LocalDateTime.now())
                    .updatedAt(LocalDateTime.now())
                    .build();

            subTasks.add(subTask);
        }

        // 批量保存子任务
        List<Task> savedTasks = taskRepository.saveAll(subTasks);

        // 创建父子关系（使用业务 ID），并设置 relationship 属性
        for (int i = 0; i < savedTasks.size(); i++) {
            Task subTask = savedTasks.get(i);
            SubTaskDefinition def = subTaskDefs.get(i);
            String relationship = def.getRelationship() != null ? def.getRelationship() : "子任务";

            String cypher = """
                MATCH (parent:Task {taskId: $parentTaskId})
                MATCH (child:Task {taskId: $childTaskId})
                MERGE (parent)-[r:PARENT_OF]->(child)
                SET r.relationship = $relationship
                """;
            neo4jClient.query(cypher)
                .bind(actualParentTaskId).to("parentTaskId")
                .bind(subTask.getTaskId()).to("childTaskId")
                .bind(relationship).to("relationship")
                .run();
        }

        // 更新父任务信息
        // sibling 模式：更新祖父任务（actualParentTaskId）
        // hierarchical 模式：更新当前任务（parentTaskId）
        String taskToUpdateId = "sibling".equals(splitMode) ? actualParentTaskId : parentTaskId;

        // 查询要更新的任务
        Task taskToUpdate = "sibling".equals(splitMode)
            ? taskRepository.findByTaskId(actualParentTaskId)
                .orElseThrow(() -> new BusinessException("祖父任务不存在: " + actualParentTaskId))
            : parentTask;

        // 如果任务已有子任务，保留原有执行模式；否则使用新的执行模式
        if (taskToUpdate.getTotalChildCount() != null && taskToUpdate.getTotalChildCount() > 0) {
            // 已有子任务，保留原有执行模式
            log.info("任务 {} 已有 {} 个子任务，保留原有执行模式: {}",
                taskToUpdate.getTaskCode(), taskToUpdate.getTotalChildCount(), taskToUpdate.getExecutionMode());
        } else {
            // 首次拆解，设置新的执行模式
            taskToUpdate.setExecutionMode(executionMode);
        }

        // 计算子任务数量（累加）
        int currentCount = taskToUpdate.getTotalChildCount() != null ? taskToUpdate.getTotalChildCount() : 0;
        int totalCount = currentCount + savedTasks.size();

        taskToUpdate.setTotalChildCount(totalCount);
        taskToUpdate.setStatus(TaskStatus.PENDING);
        taskToUpdate.setUpdatedAt(LocalDateTime.now());

        // 使用 Cypher 直接更新父任务，避免创建重复节点
        String updateParentCypher = """
            MATCH (t:Task {taskId: $taskId})
            SET t.totalChildCount = $totalChildCount,
                t.status = $status,
                t.updatedAt = $updatedAt,
                t.executionMode = CASE
                    WHEN $totalChildCount > 0 AND t.executionMode IS NULL THEN $executionMode
                    ELSE t.executionMode
                END
            RETURN t
            """;

        Map<String, Object> params = new HashMap<>();
        params.put("taskId", taskToUpdateId);
        params.put("totalChildCount", totalCount);
        params.put("status", TaskStatus.PENDING.name());
        params.put("updatedAt", LocalDateTime.now());
        params.put("executionMode", executionMode.name());

        neo4jClient.query(updateParentCypher)
            .bindAll(params)
            .run();

        // 记录操作日志 - 详细记录父子任务关系
        Map<String, Object> changes = new HashMap<>();
        changes.put("subTaskCount", savedTasks.size());
        changes.put("executionMode", executionMode.name());
        changes.put("splitMode", splitMode);  // 添加拆解模式
        changes.put("parentTaskCode", parentTask.getTaskCode());
        changes.put("parentTaskTitle", parentTask.getTitle());
        changes.put("parentTaskId", parentTask.getTaskId());

        // 记录每个子任务的详细信息
        List<Map<String, Object>> subTaskDetails = new ArrayList<>();
        for (int i = 0; i < savedTasks.size(); i++) {
            Task subTask = savedTasks.get(i);
            SubTaskDefinition def = subTaskDefs.get(i);
            Map<String, Object> detail = new HashMap<>();
            detail.put("index", i + 1);
            detail.put("subTaskCode", subTask.getTaskCode());
            detail.put("subTaskTitle", subTask.getTitle());
            detail.put("subTaskId", subTask.getTaskId());
            detail.put("relationship", def.getRelationship() != null ? def.getRelationship() : "子任务");
            detail.put("relationshipDescription",
                String.format("[%s] %s - %s",
                    subTask.getTaskCode(),
                    subTask.getTitle(),
                    def.getRelationship() != null ? def.getRelationship() : "子任务"));
            subTaskDetails.add(detail);
        }
        changes.put("subTasks", subTaskDetails);

        // 构建详细的日志描述
        StringBuilder description = new StringBuilder();

        // 确定拆解模式描述
        String modeDesc = "hierarchical".equals(splitMode) ? "层级任务" : "兄弟任务";

        if (currentCount > 0) {
            // 已有子任务，这是继续拆解
            description.append(String.format("继续拆解任务: %s (%s) [%s]\n", parentTask.getTaskCode(), parentTask.getTitle(), modeDesc));
            description.append(String.format("  原有子任务数: %d，本次新增: %d，拆解后总计: %d\n",
                currentCount, savedTasks.size(), totalCount));
            description.append(String.format("  保留原有执行模式: %s\n\n", parentTask.getExecutionMode().getDescription()));
        } else {
            // 首次拆解
            description.append(String.format("拆解任务: %s (%s) ➜ %d 个%s [执行模式: %s]\n",
                parentTask.getTaskCode(), parentTask.getTitle(), savedTasks.size(), modeDesc, executionMode.getDescription()));
        }

        description.append("新建的子任务:\n");
        for (int i = 0; i < savedTasks.size(); i++) {
            Task subTask = savedTasks.get(i);
            SubTaskDefinition def = subTaskDefs.get(i);
            String relationship = def.getRelationship() != null ? def.getRelationship() : "子任务";
            description.append(String.format("  %d. [%s] %s ➜ [%s] %s (关系: %s)\n",
                currentCount + i + 1,  // 显示为第几个子任务（从1开始）
                parentTask.getTaskCode(),
                parentTask.getTitle(),
                subTask.getTaskCode(),
                subTask.getTitle(),
                relationship));
        }

        logOperation(parentTask, operatorId, operatorName,
                com.taskcenter.domain.enums.LogAction.SPLIT,
                description.toString(),
                changes);

        log.info("任务 {} ({}) 已拆解为 {} 个子任务, 详细关系: {}",
            parentTask.getTaskCode(), parentTask.getTitle(), savedTasks.size(),
            subTaskDetails.stream()
                .map(d -> String.format("[%s➜%s]",
                    ((Map<String, Object>)d).get("parentTaskCode"),
                    ((Map<String, Object>)d).get("subTaskCode")))
                .toList());

        return savedTasks;
    }

    /**
     * 递归拆解任务（支持多级拆解）
     *
     * @param parentTaskId 父任务业务 ID
     * @param subTaskDefs  子任务定义（包含嵌套的子子任务）
     * @param operatorId   操作人业务 ID
     * @param operatorName 操作人姓名
     */
    public List<Task> splitTaskRecursive(String parentTaskId, List<SubTaskDefinition> subTaskDefs,
                                          String operatorId, String operatorName) {
        List<Task> createdTasks = new ArrayList<>();

        for (SubTaskDefinition def : subTaskDefs) {
            // 创建当前层级的子任务（递归拆解使用 hierarchical 模式）
            List<Task> subTasks = splitTask(parentTaskId,
                    List.of(new SubTaskDefinition(def.getTitle(), def.getDescription())),
                    def.getExecutionMode() != null ? def.getExecutionMode() : ExecutionMode.PARALLEL,
                    operatorId, operatorName, "hierarchical");

            createdTasks.addAll(subTasks);

            // 如果有嵌套的子任务，递归创建
            if (def.getSubTasks() != null && !def.getSubTasks().isEmpty()) {
                for (Task subTask : subTasks) {
                    List<Task> nestedTasks = splitTaskRecursive(subTask.getTaskId(), def.getSubTasks(),
                            operatorId, operatorName);
                    createdTasks.addAll(nestedTasks);
                }
            }
        }

        return createdTasks;
    }

    /**
     * 子任务定义
     */
    public static class SubTaskDefinition {
        private String title;
        private String description;
        private String relationship;  // 与父任务的关系描述
        private ExecutionMode executionMode;
        private List<SubTaskDefinition> subTasks;

        public SubTaskDefinition(String title, String description) {
            this.title = title;
            this.description = description;
            this.relationship = "子任务";  // 默认关系
        }

        public SubTaskDefinition(String title, String description, ExecutionMode executionMode,
                                  List<SubTaskDefinition> subTasks) {
            this.title = title;
            this.description = description;
            this.relationship = "子任务";  // 默认关系
            this.executionMode = executionMode;
            this.subTasks = subTasks;
        }

        // Getters and Setters
        public String getTitle() { return title; }
        public String getDescription() { return description; }
        public String getRelationship() { return relationship; }
        public void setRelationship(String relationship) { this.relationship = relationship; }
        public ExecutionMode getExecutionMode() { return executionMode; }
        public List<SubTaskDefinition> getSubTasks() { return subTasks; }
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
