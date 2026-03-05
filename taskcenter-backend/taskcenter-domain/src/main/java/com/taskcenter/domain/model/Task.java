package com.taskcenter.domain.model;

import com.fasterxml.jackson.annotation.JsonIgnore;
import com.taskcenter.domain.enums.ExecutionMode;
import com.taskcenter.domain.enums.TaskStatus;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.springframework.data.annotation.Id;
import org.springframework.data.annotation.Transient;
import org.springframework.data.annotation.Version;
import org.springframework.data.neo4j.core.schema.Node;
import org.springframework.data.neo4j.core.schema.Property;
import org.springframework.data.neo4j.core.schema.Relationship;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/**
 * 任务领域模型（Neo4j 图节点）
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Node("Task")
public class Task {
    /**
     * Neo4j 内部节点ID（仅框架使用，业务代码禁止使用）
     */
    @Id
    @JsonIgnore
    private Long id;

    /**
     * 业务主键ID（雪花算法生成，所有业务操作使用此ID）
     */
    @Property("taskId")
    private String taskId;

    /**
     * 任务编号 - 人类可读的唯一标识
     */
    @Property("taskCode")
    private String taskCode;

    /**
     * 任务标题
     */
    @Property("title")
    private String title;

    /**
     * 任务描述
     */
    @Property("description")
    private String description;

    /**
     * 创建人ID（Boss，雪花算法生成）
     */
    @Property("createdBy")
    private String createdBy;

    /**
     * 分配人ID（Manager，雪花算法生成）
     */
    @Property("assignedBy")
    private String assignedBy;

    /**
     * 当前执行人ID（Worker，雪花算法生成）
     */
    @Property("currentAssignee")
    private String currentAssignee;

    /**
     * 父任务ID（雪花算法生成）
     */
    @Property("parentId")
    private String parentId;

    /**
     * 执行模式
     */
    @Property("executionMode")
    private ExecutionMode executionMode;

    /**
     * 任务状态
     */
    @Property("status")
    private TaskStatus status;

    /**
     * 进度百分比 (0-100)
     */
    @Builder.Default
    @Property("progressPercentage")
    private Integer progressPercentage = 0;

    /**
     * 已完成子任务数
     */
    @Builder.Default
    @Property("completedChildCount")
    private Integer completedChildCount = 0;

    /**
     * 总子任务数
     */
    @Builder.Default
    @Property("totalChildCount")
    private Integer totalChildCount = 0;

    /**
     * 计划开始日期
     */
    @Property("plannedStartDate")
    private LocalDateTime plannedStartDate;

    /**
     * 计划结束日期
     */
    @Property("plannedEndDate")
    private LocalDateTime plannedEndDate;

    /**
     * 截止日期
     */
    @Property("deadline")
    private LocalDateTime deadline;

    /**
     * 实际开始日期
     */
    @Property("actualStartDate")
    private LocalDateTime actualStartDate;

    /**
     * 实际结束日期
     */
    @Property("actualEndDate")
    private LocalDateTime actualEndDate;

    /**
     * 交接历史（不持久化到数据库）
     */
    @Builder.Default
    @Transient
    private List<TransferRecord> transferHistory = new ArrayList<>();

    /**
     * 进度历史（不持久化到数据库）
     */
    @Builder.Default
    @Transient
    private List<ProgressSnapshot> progressHistory = new ArrayList<>();

    /**
     * 创建时间
     */
    @Property("createdAt")
    private LocalDateTime createdAt;

    /**
     * 更新时间
     */
    @Property("updatedAt")
    private LocalDateTime updatedAt;

    /**
     * 乐观锁版本号（Neo4j 要求 Long 类型）
     */
    @Version
    private Long version;

    // ==================== Neo4j 图关系 ====================

    /**
     * 子任务关系（PARENT_OF，反向为CHILD_OF）
     */
    @JsonIgnore
    @Relationship(type = "PARENT_OF", direction = Relationship.Direction.OUTGOING)
    private List<Task> childTasks;

    /**
     * 父任务关系
     */
    @JsonIgnore
    @Relationship(type = "PARENT_OF", direction = Relationship.Direction.INCOMING)
    private Task parentTask;

    /**
     * 当前分配的用户关系（ASSIGNED_TO）
     */
    @JsonIgnore
    @Relationship(type = "ASSIGNED_TO", direction = Relationship.Direction.OUTGOING)
    private User currentAssigneeUser;

    /**
     * 交接记录
     */
    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class TransferRecord {
        private String fromUserId;
        private String fromUserName;
        private String toUserId;
        private String toUserName;
        private String reason;
        private LocalDateTime transferTime;
        private String operatorId;
        private String operatorName;
    }

    /**
     * 进度快照
     */
    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class ProgressSnapshot {
        private Integer progressPercentage;
        private String workDescription;
        private TaskStatus status;
        private String reportedBy;
        private String reporterName;
        private LocalDateTime recordedAt;
    }
}
