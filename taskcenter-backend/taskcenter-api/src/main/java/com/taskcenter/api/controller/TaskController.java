package com.taskcenter.api.controller;

import com.taskcenter.api.dto.TaskDTO;
import com.taskcenter.api.dto.request.AssignTaskRequest;
import com.taskcenter.api.dto.request.CreateTaskRequest;
import com.taskcenter.api.dto.request.ReportProgressRequest;
import com.taskcenter.api.dto.request.SplitTaskRequest;
import com.taskcenter.api.dto.request.TransferTaskRequest;
import com.taskcenter.common.response.PageResult;
import com.taskcenter.common.response.Result;
import com.taskcenter.common.util.IdGenerator;
import com.taskcenter.domain.enums.ExecutionMode;
import com.taskcenter.domain.enums.UserRole;
import com.taskcenter.domain.model.Task;
import com.taskcenter.domain.model.User;
import com.taskcenter.service.TaskAssignmentService;
import com.taskcenter.service.TaskService;
import com.taskcenter.service.TaskSplitService;
import com.taskcenter.service.TaskTransferService;
import com.taskcenter.service.UserService;
import com.taskcenter.service.dto.TaskGraphDTO;
import com.taskcenter.service.dto.TaskTreeDTO;
import com.taskcenter.service.dto.TaskTreeSummaryDTO;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.stream.Collectors;

/**
 * 任务管理API
 *
 * 注意：所有 API 接口使用业务 ID（taskId），禁止使用 Neo4j 内部 ID
 */
@RestController
@RequestMapping("/api/tasks")
@RequiredArgsConstructor
@CrossOrigin(origins = "*")
public class TaskController {

    private final TaskService taskService;
    private final TaskSplitService taskSplitService;
    private final TaskAssignmentService taskAssignmentService;
    private final TaskTransferService taskTransferService;
    private final UserService userService;

    /**
     * 创建任务（根任务）
     */
    @PostMapping("/create")
    public Result<TaskDTO> createTask(@RequestBody CreateTaskRequest request) {
        Task task = taskService.createTask(
                request.getTitle(),
                request.getDescription(),
                request.getCreatedBy(),
                request.getPlannedStartDate(),
                request.getPlannedEndDate()
        );
        return Result.success(toDTO(task));
    }

    /**
     * 拆解任务
     */
    @PostMapping("/split")
    public Result<List<TaskDTO>> splitTask(@RequestBody SplitTaskRequest request) {
        List<TaskSplitService.SubTaskDefinition> subTaskDefs = request.getSubTasks().stream()
                .map(def -> {
                    TaskSplitService.SubTaskDefinition subDef = new TaskSplitService.SubTaskDefinition(def.getTitle(), def.getDescription());
                    subDef.setRelationship(def.getRelationship());
                    return subDef;
                })
                .collect(Collectors.toList());

        List<Task> subTasks = taskSplitService.splitTask(
                request.getParentTaskId(),
                subTaskDefs,
                request.getExecutionMode(),
                request.getOperatorId(),
                request.getOperatorName(),
                request.getSplitMode()  // 传递拆解模式
        );

        return Result.success(subTasks.stream().map(this::toDTO).collect(Collectors.toList()));
    }

    /**
     * 分配任务
     */
    @PostMapping("/assign")
    public Result<TaskDTO> assignTask(@RequestBody AssignTaskRequest request) {
        Task task = taskAssignmentService.assignTask(
                request.getTaskId(),
                request.getWorkerId(),
                request.getAgentId(),
                request.getAgentName()
        );
        return Result.success(toDTO(task));
    }

    /**
     * 上报进度
     */
    @PostMapping("/progress")
    public Result<TaskDTO> reportProgress(@RequestBody ReportProgressRequest request) {
        Task task = taskService.reportProgress(
                request.getTaskId(),
                request.getReporterId(),
                request.getProgressPercentage(),
                request.getWorkDescription(),
                request.getStatus()
        );
        return Result.success(toDTO(task));
    }

    /**
     * 交接任务
     */
    @PostMapping("/transfer")
    public Result<TaskDTO> transferTask(@RequestBody TransferTaskRequest request) {
        Task task = taskTransferService.transferTask(
                request.getTaskId(),
                request.getToWorkerId(),
                request.getReason(),
                request.isResetProgress(),
                request.getAgentId(),
                request.getAgentName()
        );
        return Result.success(toDTO(task));
    }

    /**
     * 查询任务详情（使用业务 ID）
     */
    @GetMapping("/get")
    public Result<TaskDTO> getTask(@RequestParam String taskId) {
        Task task = taskService.getTaskById(taskId);
        return Result.success(toDTO(task));
    }

    /**
     * 查询任务树
     */
    @GetMapping("/tree")
    public Result<List<TaskDTO>> getTaskTree(@RequestParam String taskId) {
        List<Task> tasks = taskService.getTaskTree(taskId);
        return Result.success(tasks.stream().map(this::toDTO).collect(Collectors.toList()));
    }

    /**
     * 查询任务图（节点-链接格式）
     */
    @GetMapping("/graph")
    public Result<TaskGraphDTO> getTaskGraph(@RequestParam String taskId) {
        TaskGraphDTO graph = taskService.getTaskGraph(taskId);
        return Result.success(graph);
    }

    /**
     * 获取任务树形结构（包含嵌套的父子关系）
     */
    @GetMapping("/tree-structure")
    public Result<TaskTreeDTO> getTaskTreeStructure(@RequestParam String taskId) {
        TaskTreeDTO tree = taskService.getTaskTreeWithRelations(taskId);
        return Result.success(tree);
    }

    /**
     * 获取任务树概要
     */
    @GetMapping("/tree-summary")
    public Result<TaskTreeSummaryDTO> getTaskTreeSummary(@RequestParam String taskId) {
        TaskTreeSummaryDTO summary = taskService.getTaskTreeSummary(taskId);
        return Result.success(summary);
    }

    /**
     * 获取任务树文本概要
     */
    @GetMapping(value = "/tree-summary/text", produces = "text/plain;charset=UTF-8")
    public String getTaskTreeTextSummary(@RequestParam String taskId) {
        return taskService.getTaskTreeTextSummary(taskId);
    }

    /**
     * 查询根任务列表（分页）
     */
    @GetMapping("/root")
    public Result<PageResult<TaskDTO>> getRootTasks(
            @RequestParam(defaultValue = "1") Integer current,
            @RequestParam(defaultValue = "10") Integer size) {
        // 分页查询根任务
        List<Task> allTasks = taskService.getRootTasks();
        Long total = (long) allTasks.size();

        // 计算分页
        int fromIndex = (current - 1) * size;
        int toIndex = Math.min(fromIndex + size, allTasks.size());

        List<Task> pagedTasks = allTasks.subList(fromIndex, toIndex);
        List<TaskDTO> taskDTOs = pagedTasks.stream().map(this::toDTO).collect(Collectors.toList());

        PageResult<TaskDTO> pageResult = PageResult.of(taskDTOs, total, current, size);
        return Result.success(pageResult);
    }

    /**
     * 根据角色查询任务列表
     */
    @GetMapping("/by-role")
    public Result<List<TaskDTO>> getTasksByRole(@RequestParam String userId) {
        User user = userService.getUserByUserId(userId);
        List<Task> tasks = taskService.getTasksByRole(userId, user.getRole());
        return Result.success(tasks.stream().map(this::toDTO).collect(Collectors.toList()));
    }

    /**
     * 取消任务
     */
    @PostMapping("/cancel")
    public Result<TaskDTO> cancelTask(@RequestParam String taskId, @RequestParam String operatorId, @RequestParam String reason) {
        Task task = taskService.cancelTask(taskId, operatorId, reason);
        return Result.success(toDTO(task));
    }

    /**
     * 转换为DTO（使用业务ID）
     */
    private TaskDTO toDTO(Task task) {
        return TaskDTO.builder()
                .taskId(task.getTaskId())                  // 业务主键（雪花算法）
                .taskCode(task.getTaskCode())
                .title(task.getTitle())
                .description(task.getDescription())
                .parentId(task.getParentId())               // 父任务业务ID
                .createdBy(task.getCreatedBy())             // 创建人业务ID
                .assignedBy(task.getAssignedBy())           // 分配人业务ID
                .currentAssignee(task.getCurrentAssignee()) // 当前执行人业务ID
                .executionMode(task.getExecutionMode())
                .status(task.getStatus())
                .progressPercentage(task.getProgressPercentage())
                .completedChildCount(task.getCompletedChildCount())
                .totalChildCount(task.getTotalChildCount())
                .plannedStartDate(task.getPlannedStartDate())
                .plannedEndDate(task.getPlannedEndDate())
                .deadline(task.getDeadline())
                .actualStartDate(task.getActualStartDate())
                .actualEndDate(task.getActualEndDate())
                .transferHistory(task.getTransferHistory())
                .progressHistory(task.getProgressHistory())
                .createdAt(task.getCreatedAt())
                .updatedAt(task.getUpdatedAt())
                .build();
    }
}
