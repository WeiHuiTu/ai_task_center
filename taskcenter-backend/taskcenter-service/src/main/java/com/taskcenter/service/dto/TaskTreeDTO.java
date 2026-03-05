package com.taskcenter.service.dto;

import com.taskcenter.domain.enums.ExecutionMode;
import com.taskcenter.domain.enums.TaskStatus;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/**
 * 任务树形结构DTO（Service层）
 *
 * 注意：所有ID字段均使用业务ID（雪花算法生成），禁止使用Neo4j内部ID
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class TaskTreeDTO {
    /**
     * 任务业务ID（雪花算法生成）
     */
    private String taskId;

    /**
     * 任务编号 - 人类可读
     */
    private String taskCode;

    private String title;
    private String description;

    /**
     * 父任务业务ID
     */
    private String parentId;

    /**
     * 创建人业务ID
     */
    private String createdBy;

    /**
     * 分配人业务ID
     */
    private String assignedBy;

    /**
     * 当前执行人业务ID
     */
    private String currentAssignee;

    private ExecutionMode executionMode;
    private TaskStatus status;
    private Integer progressPercentage;
    private Integer completedChildCount;
    private Integer totalChildCount;
    private LocalDateTime plannedStartDate;
    private LocalDateTime plannedEndDate;
    private LocalDateTime actualStartDate;
    private LocalDateTime actualEndDate;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;

    /**
     * 子任务列表（递归结构）
     */
    @Builder.Default
    private List<TaskTreeDTO> children = new ArrayList<>();
}
