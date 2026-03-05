package com.taskcenter.service;

import com.taskcenter.common.exception.BusinessException;
import com.taskcenter.common.util.IdGenerator;
import com.taskcenter.domain.enums.TaskStatus;
import com.taskcenter.domain.model.Task;
import com.taskcenter.domain.model.Task.ProgressSnapshot;
import com.taskcenter.domain.model.TaskLog;
import com.taskcenter.domain.model.TaskProgress;
import com.taskcenter.domain.repository.TaskLogRepository;
import com.taskcenter.domain.repository.TaskProgressRepository;
import com.taskcenter.domain.repository.TaskRepository;
import com.taskcenter.domain.repository.UserRepository;
import com.taskcenter.service.dto.TaskGraphDTO;
import com.taskcenter.service.dto.TaskTreeDTO;
import com.taskcenter.service.dto.TaskTreeSummaryDTO;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.neo4j.core.Neo4jClient;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 任务服务
 *
 * 注意：所有方法必须使用业务 ID（taskId），禁止使用 Neo4j 内部 ID
 */
@Slf4j
@Service
public class TaskService {

    private final TaskRepository taskRepository;
    private final UserRepository userRepository;
    private final TaskProgressRepository progressRepository;
    private final TaskLogRepository taskLogRepository;
    private final ProgressAggregationService progressAggregationService;
    private final Neo4jClient neo4jClient;

    public TaskService(TaskRepository taskRepository,
                       UserRepository userRepository,
                       TaskProgressRepository progressRepository,
                       TaskLogRepository taskLogRepository,
                       ProgressAggregationService progressAggregationService,
                       Neo4jClient neo4jClient) {
        this.taskRepository = taskRepository;
        this.userRepository = userRepository;
        this.progressRepository = progressRepository;
        this.taskLogRepository = taskLogRepository;
        this.progressAggregationService = progressAggregationService;
        this.neo4jClient = neo4jClient;
    }

    /**
     * 创建任务（根任务）
     */
    public Task createTask(String title, String description, String createdBy,
                           LocalDateTime plannedStartDate, LocalDateTime plannedEndDate) {

        // 验证创建人存在
        userRepository.findByUserId(createdBy)
                .orElseThrow(() -> new BusinessException("创建人不存在: " + createdBy));

        // 生成业务 ID（雪花算法）
        String taskId = IdGenerator.generateIdAsString();

        // 生成任务编号
        String taskCode = IdGenerator.generateTaskCode();

        Task task = Task.builder()
                .taskId(taskId)                          // 业务主键（雪花算法）
                .taskCode(taskCode)
                .title(title)
                .description(description)
                .createdBy(createdBy)
                .executionMode(null)
                .status(TaskStatus.DRAFT)
                .progressPercentage(0)
                .completedChildCount(0)
                .totalChildCount(0)
                .plannedStartDate(plannedStartDate)
                .plannedEndDate(plannedEndDate)
                .transferHistory(new java.util.ArrayList<>())
                .progressHistory(new java.util.ArrayList<>())
                .createdAt(LocalDateTime.now())
                .updatedAt(LocalDateTime.now())
                .build();

        Task savedTask = taskRepository.save(task);

        // 记录操作日志
        logOperation(savedTask, createdBy, createdBy,
                com.taskcenter.domain.enums.LogAction.CREATE,
                "创建根任务",
                null);

        log.info("创建任务: taskId={}, taskCode={}", taskId, taskCode);

        return savedTask;
    }

    /**
     * 上报任务进度
     */
    public Task reportProgress(String taskId, String reporterId, int progressPercentage,
                                String workDescription, TaskStatus status) {
        // 使用业务 ID 查询任务
        Task task = taskRepository.findByTaskId(taskId)
                .orElseThrow(() -> new BusinessException("任务不存在: " + taskId));

        // 验证上报人（如果任务未分配，允许任何人上报）
        if (task.getCurrentAssignee() != null && !task.getCurrentAssignee().equals(reporterId)) {
            throw new BusinessException("只有当前执行人才能上报进度");
        }

        // 验证进度范围
        if (progressPercentage < 0 || progressPercentage > 100) {
            throw new BusinessException("进度百分比必须在0-100之间");
        }

        // 获取上报人信息
        var reporter = userRepository.findByUserId(reporterId)
                .orElseThrow(() -> new BusinessException("上报人不存在: " + reporterId));

        // 记录进度历史
        ProgressSnapshot snapshot = ProgressSnapshot.builder()
                .progressPercentage(progressPercentage)
                .workDescription(workDescription)
                .status(status)
                .reportedBy(reporterId)
                .reporterName(reporter.getUsername())
                .recordedAt(LocalDateTime.now())
                .build();

        task.getProgressHistory().add(snapshot);

        // 保存进度记录
        TaskProgress progress = TaskProgress.builder()
                .taskId(taskId)                          // 使用业务 ID
                .reportedBy(reporterId)
                .reporterName(reporter.getUsername())
                .progressPercentage(progressPercentage)
                .workDescription(workDescription)
                .status(status)
                .reportedAt(LocalDateTime.now())
                .build();

        progressRepository.save(progress);

        // 更新任务进度
        int oldProgress = task.getProgressPercentage();
        task.setProgressPercentage(progressPercentage);
        task.setStatus(status);
        task.setUpdatedAt(LocalDateTime.now());

        // 如果进度100%，设置实际结束时间
        if (progressPercentage >= 100 && status == TaskStatus.COMPLETED) {
            task.setActualEndDate(LocalDateTime.now());
        }

        Task savedTask = taskRepository.save(task);

        // 记录操作日志
        Map<String, Object> changes = new HashMap<>();
        changes.put("oldProgress", oldProgress);
        changes.put("newProgress", progressPercentage);
        changes.put("status", status);

        logOperation(task, reporterId, reporter.getUsername(),
                com.taskcenter.domain.enums.LogAction.REPORT,
                String.format("上报进度: %d%% - %s", progressPercentage, workDescription),
                changes);

        log.info("任务 {} 进度上报: {}%", task.getTaskCode(), progressPercentage);

        // 聚合进度到父任务（如果有父任务）
        progressAggregationService.aggregateProgressToParent(taskId);

        return savedTask;
    }

    /**
     * 查询任务详情（使用业务 ID）
     */
    public Task getTaskById(String taskId) {
        return taskRepository.findByTaskId(taskId)
                .orElseThrow(() -> new BusinessException("任务不存在: " + taskId));
    }

    /**
     * 根据任务编号查询
     */
    public Task getTaskByCode(String taskCode) {
        return taskRepository.findByTaskCode(taskCode)
                .orElseThrow(() -> new BusinessException("任务不存在: " + taskCode));
    }

    /**
     * 查询任务树（扁平列表，包含根任务）
     * 使用业务 ID 查询根任务及其所有子孙节点
     */
    public List<Task> getTaskTree(String rootTaskId) {
        // 先获取根任务
        Task rootTask = taskRepository.findByTaskId(rootTaskId)
                .orElseThrow(() -> new BusinessException("任务不存在: " + rootTaskId));

        // 获取所有子孙节点
        List<Task> descendants = taskRepository.findTaskTree(rootTaskId);

        // 将根任务添加到列表开头
        List<Task> result = new java.util.ArrayList<>();
        result.add(rootTask);
        result.addAll(descendants);

        return result;
    }

    /**
     * 查询任务图（节点-链接格式）
     * 使用业务 ID 查询根任务及其所有子孙节点，返回图论格式的数据
     */
    public TaskGraphDTO getTaskGraph(String rootTaskId) {
        // 先获取根任务
        Task rootTask = taskRepository.findByTaskId(rootTaskId)
                .orElseThrow(() -> new BusinessException("任务不存在: " + rootTaskId));

        // 获取所有子孙节点
        List<Task> allTasks = taskRepository.findTaskTree(rootTaskId);

        // 构建节点映射（用于快速查找）
        Map<String, Task> taskMap = new HashMap<>();
        taskMap.put(rootTask.getTaskId(), rootTask);
        for (Task task : allTasks) {
            taskMap.put(task.getTaskId(), task);
        }

        // 构建节点和链接列表
        List<TaskGraphDTO.TaskGraphNodeDTO> nodes = new java.util.ArrayList<>();
        List<TaskGraphDTO.TaskGraphLinkDTO> links = new java.util.ArrayList<>();

        // 添加根任务节点
        nodes.add(convertToGraphNode(rootTask));

        // 添加所有子孙任务节点和关系
        for (Task task : allTasks) {
            nodes.add(convertToGraphNode(task));

            // 如果任务有父任务且父任务在结果集中，添加父子关系链接
            if (task.getParentId() != null && taskMap.containsKey(task.getParentId())) {
                // 查询关系上的 relationship 属性
                String relationship = getRelationshipFromNeo4j(task.getParentId(), task.getTaskId());

                links.add(TaskGraphDTO.TaskGraphLinkDTO.builder()
                        .source(task.getParentId())  // 父任务ID
                        .target(task.getTaskId())    // 子任务ID
                        .relation("PARENT_OF")
                        .relationship(relationship)  // 关系描述
                        .build());
            }
        }

        return TaskGraphDTO.builder()
                .nodes(nodes)
                .links(links)
                .build();
    }

    /**
     * 从 Neo4j 查询父子关系上的 relationship 属性
     */
    private String getRelationshipFromNeo4j(String parentTaskId, String childTaskId) {
        String cypher = """
            MATCH (parent:Task {taskId: $parentTaskId})-[r:PARENT_OF]->(child:Task {taskId: $childTaskId})
            RETURN r.relationship AS relationship
            """;

        try {
            var result = neo4jClient.query(cypher)
                .bind(parentTaskId).to("parentTaskId")
                .bind(childTaskId).to("childTaskId")
                .fetchAs(String.class)
                .one();

            return result.orElse("子任务");
        } catch (Exception e) {
            log.warn("查询任务关系属性失败: parentId={}, childId={}, error={}", parentTaskId, childTaskId, e.getMessage());
            return "子任务";
        }
    }

    /**
     * 将Task实体转换为图节点DTO
     */
    private TaskGraphDTO.TaskGraphNodeDTO convertToGraphNode(Task task) {
        return TaskGraphDTO.TaskGraphNodeDTO.builder()
                .taskId(task.getTaskId())
                .taskCode(task.getTaskCode())
                .title(task.getTitle())
                .description(task.getDescription())
                .parentId(task.getParentId())
                .createdBy(task.getCreatedBy())
                .currentAssignee(task.getCurrentAssignee())
                .executionMode(task.getExecutionMode() != null ? task.getExecutionMode().name() : null)
                .status(task.getStatus().name())
                .progressPercentage(task.getProgressPercentage())
                .completedChildCount(task.getCompletedChildCount())
                .totalChildCount(task.getTotalChildCount())
                .build();
    }

    /**
     * 查询任务树（嵌套结构，包含关系）
     * 使用业务 ID 查询根任务及其所有子孙节点，返回带嵌套children的树形结构
     */
    public TaskTreeDTO getTaskTreeWithRelations(String rootTaskId) {
        // 先获取根任务
        Task rootTask = taskRepository.findByTaskId(rootTaskId)
                .orElseThrow(() -> new BusinessException("任务不存在: " + rootTaskId));

        // 递归构建树形结构
        return buildTreeWithRelations(rootTask);
    }

    /**
     * 递归构建任务树（包含完整的父子关系）
     */
    private TaskTreeDTO buildTreeWithRelations(Task parent) {
        TaskTreeDTO dto = TaskTreeDTO.builder()
                .taskId(parent.getTaskId())
                .taskCode(parent.getTaskCode())
                .title(parent.getTitle())
                .description(parent.getDescription())
                .parentId(parent.getParentId())
                .createdBy(parent.getCreatedBy())
                .assignedBy(parent.getAssignedBy())
                .currentAssignee(parent.getCurrentAssignee())
                .executionMode(parent.getExecutionMode())
                .status(parent.getStatus())
                .progressPercentage(parent.getProgressPercentage())
                .completedChildCount(parent.getCompletedChildCount())
                .totalChildCount(parent.getTotalChildCount())
                .plannedStartDate(parent.getPlannedStartDate())
                .plannedEndDate(parent.getPlannedEndDate())
                .actualStartDate(parent.getActualStartDate())
                .actualEndDate(parent.getActualEndDate())
                .createdAt(parent.getCreatedAt())
                .updatedAt(parent.getUpdatedAt())
                .children(new java.util.ArrayList<>())
                .build();

        // 查找直接子任务（使用业务ID）
        List<Task> directChildren = taskRepository.findByParentId(parent.getTaskId());

        // 递归构建子任务树
        for (Task child : directChildren) {
            TaskTreeDTO childDto = buildTreeWithRelations(child);
            dto.getChildren().add(childDto);
        }

        return dto;
    }

    /**
     * 构建任务树形结构
     * 使用业务 ID 查询
     */
    public TaskTreeDTO buildTaskTree(String rootTaskId) {
        Task rootTask = taskRepository.findByTaskId(rootTaskId)
                .orElseThrow(() -> new BusinessException("任务不存在: " + rootTaskId));

        return buildTreeRecursive(rootTask);
    }

    /**
     * 递归构建树形结构（使用业务ID）
     */
    private TaskTreeDTO buildTreeRecursive(Task parent) {
        TaskTreeDTO dto = TaskTreeDTO.builder()
                .taskId(parent.getTaskId())               // 业务主键（雪花算法）
                .taskCode(parent.getTaskCode())
                .title(parent.getTitle())
                .description(parent.getDescription())
                .parentId(parent.getParentId())            // 父任务业务ID
                .createdBy(parent.getCreatedBy())         // 创建人业务ID
                .assignedBy(parent.getAssignedBy())       // 分配人业务ID
                .currentAssignee(parent.getCurrentAssignee()) // 当前执行人业务ID
                .executionMode(parent.getExecutionMode())
                .status(parent.getStatus())
                .progressPercentage(parent.getProgressPercentage())
                .completedChildCount(parent.getCompletedChildCount())
                .totalChildCount(parent.getTotalChildCount())
                .plannedStartDate(parent.getPlannedStartDate())
                .plannedEndDate(parent.getPlannedEndDate())
                .actualStartDate(parent.getActualStartDate())
                .actualEndDate(parent.getActualEndDate())
                .createdAt(parent.getCreatedAt())
                .updatedAt(parent.getUpdatedAt())
                .children(new java.util.ArrayList<>())
                .build();

        // 查找直接子任务（使用业务ID）
        List<Task> directChildren = taskRepository.findByParentId(parent.getTaskId());

        // 递归构建子任务
        for (Task child : directChildren) {
            TaskTreeDTO childDto = buildTreeRecursive(child);
            dto.getChildren().add(childDto);
        }

        return dto;
    }

    /**
     * 获取任务树概要
     */
    public TaskTreeSummaryDTO getTaskTreeSummary(String rootTaskId) {
        TaskTreeDTO tree = buildTaskTree(rootTaskId);
        List<Task> allTasks = getTaskTree(rootTaskId);

        // 统计各状态任务数
        Map<TaskStatus, Integer> statusStats = new java.util.HashMap<>();
        for (TaskStatus status : TaskStatus.values()) {
            statusStats.put(status, 0);
        }
        for (Task task : allTasks) {
            statusStats.merge(task.getStatus(), 1, Integer::sum);
        }

        // 计算整体完成情况
        boolean allCompleted = allTasks.stream()
                .allMatch(task -> task.getStatus() == TaskStatus.COMPLETED);
        int overallProgress = tree.getProgressPercentage();

        return TaskTreeSummaryDTO.builder()
                .rootTask(tree)
                .totalTasks(allTasks.size())
                .statusStats(statusStats)
                .overallProgress(overallProgress)
                .allCompleted(allCompleted)
                .build();
    }

    /**
     * 获取任务树文本概要
     */
    public String getTaskTreeTextSummary(String taskId) {
        // 获取当前任务（使用业务 ID）
        Task currentTask = taskRepository.findByTaskId(taskId)
                .orElseThrow(() -> new BusinessException("任务不存在: " + taskId));

        TaskTreeDTO tree = buildTaskTree(taskId);

        StringBuilder sb = new StringBuilder();

        // 当前任务信息
        sb.append("## 当前任务\n\n");
        sb.append("**").append(currentTask.getTitle()).append("**  \n");
        sb.append("编号: `").append(currentTask.getTaskCode()).append("`  \n");
        sb.append("ID: `").append(currentTask.getTaskId()).append("`  \n");
        if (currentTask.getDescription() != null && !currentTask.getDescription().isEmpty()) {
            sb.append("描述: ").append(currentTask.getDescription()).append("  \n");
        }
        sb.append("状态: ").append(getStatusLabel(currentTask.getStatus())).append("  \n");
        sb.append("进度: ").append(currentTask.getProgressPercentage()).append("%  \n");
        if (currentTask.getTotalChildCount() > 0) {
            sb.append("子任务: ").append(currentTask.getCompletedChildCount())
                    .append("/").append(currentTask.getTotalChildCount()).append("  \n");
        }
        if (currentTask.getCurrentAssignee() != null) {
            sb.append("执行人: `").append(currentTask.getCurrentAssignee()).append("`  \n");
        }
        sb.append("\n");

        // 任务树结构
        sb.append("## 任务树\n\n");
        buildTreeTextMarkdown(sb, tree, 0);

        return sb.toString();
    }

    /**
     * 递归构建Markdown格式的树形文本
     */
    private void buildTreeTextMarkdown(StringBuilder sb, TaskTreeDTO task, int depth) {
        String indent = "  ".repeat(depth);
        String prefix = depth == 0 ? "" : "* ";

        sb.append(indent).append(prefix);
        sb.append("[").append(task.getTaskCode()).append("] ");
        sb.append(task.getTitle());
        sb.append(" (").append(task.getStatus() == TaskStatus.COMPLETED ? "✓" : "")
                .append(task.getProgressPercentage()).append("%)  \n");

        // 子任务
        if (task.getChildren() != null && !task.getChildren().isEmpty()) {
            for (TaskTreeDTO child : task.getChildren()) {
                buildTreeTextMarkdown(sb, child, depth + 1);
            }
        }
    }

    /**
     * 递归构建树形文本
     */
    private void buildTreeText(StringBuilder sb, TaskTreeDTO task, int depth) {
        String indent = "  ".repeat(depth);
        String prefix = depth == 0 ? "" : (depth == 1 ? "└─ " : "└─ ");

        sb.append(indent).append(prefix);
        sb.append("[").append(task.getTaskCode()).append("] ");
        sb.append(task.getTitle());
        sb.append(" (").append(getStatusLabel(task.getStatus())).append(") ");
        sb.append(task.getProgressPercentage()).append("%\n");

        // 子任务
        if (task.getChildren() != null && !task.getChildren().isEmpty()) {
            for (TaskTreeDTO child : task.getChildren()) {
                buildTreeText(sb, child, depth + 1);
            }
        }
    }

    /**
     * 获取状态标签
     */
    private String getStatusLabel(TaskStatus status) {
        if (status == null) return "未知";
        return switch (status) {
            case DRAFT -> "草稿";
            case PENDING -> "待分配";
            case READY -> "准备就绪";
            case READY_TO_ASSIGN -> "准备分配";
            case IN_PROGRESS -> "进行中";
            case PARTIALLY_COMPLETED -> "部分完成";
            case COMPLETED -> "已完成 ✓";
            case FAILED -> "已失败 ✗";
            case CANCELLED -> "已取消";
        };
    }

    /**
     * 获取执行模式标签
     */
    private String getExecutionModeLabel(com.taskcenter.domain.enums.ExecutionMode mode) {
        if (mode == null) return "未设置";
        return switch (mode) {
            case PARALLEL -> "并行执行";
            case SERIAL -> "串行执行";
        };
    }

    /**
     * 格式化日期时间
     */
    private String formatDateTime(LocalDateTime dateTime) {
        if (dateTime == null) return "未设置";
        return dateTime.format(java.time.format.DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss"));
    }

    /**
     * 查询根任务列表
     */
    public List<Task> getRootTasks() {
        return taskRepository.findRootTasks();
    }

    /**
     * 根据角色查询任务列表
     */
    public List<Task> getTasksByRole(String userId, com.taskcenter.domain.enums.UserRole role) {
        var user = userRepository.findByUserId(userId)
                .orElseThrow(() -> new BusinessException("用户不存在: " + userId));

        return switch (role) {
            case Boss -> taskRepository.findByCreatedBy(user.getUserId());
            case Manager -> taskRepository.findAll(); // 经理可以看到所有任务
            case Worker -> taskRepository.findByCurrentAssignee(userId);
        };
    }

    /**
     * 取消任务（使用业务 ID）
     */
    public Task cancelTask(String taskId, String operatorId, String reason) {
        Task task = taskRepository.findByTaskId(taskId)
                .orElseThrow(() -> new BusinessException("任务不存在: " + taskId));

        if (task.getStatus().isTerminal()) {
            throw new BusinessException("任务已结束，无法取消");
        }

        Map<String, Object> changes = new HashMap<>();
        changes.put("oldStatus", task.getStatus());
        changes.put("newStatus", TaskStatus.CANCELLED);
        changes.put("reason", reason);

        task.setStatus(TaskStatus.CANCELLED);
        task.setUpdatedAt(LocalDateTime.now());

        Task savedTask = taskRepository.save(task);

        // 记录日志
        logOperation(task, operatorId, operatorId,
                com.taskcenter.domain.enums.LogAction.CANCEL,
                "取消任务: " + reason,
                changes);

        // 取消所有子任务（使用业务 ID）
        List<Task> childTasks = taskRepository.findByParentId(taskId);
        for (Task child : childTasks) {
            if (!child.getStatus().isTerminal()) {
                cancelTask(child.getTaskId(), operatorId, "父任务被取消");
            }
        }

        return savedTask;
    }

    /**
     * 记录操作日志（使用业务 ID）
     */
    private void logOperation(Task task, String operatorId, String operatorName,
                              com.taskcenter.domain.enums.LogAction action,
                              String description, Map<String, Object> changes) {
        TaskLog log = new TaskLog();
        log.setTaskId(task.getTaskId());                  // 使用业务 ID
        log.setTaskCode(task.getTaskCode());
        log.setOperatorId(operatorId);
        log.setOperatorName(operatorName);
        log.setAction(action);
        log.setActionDescription(description);
        log.setCreatedAt(LocalDateTime.now());
        log.setChangesFromMap(changes);

        taskLogRepository.save(log);
    }
}
