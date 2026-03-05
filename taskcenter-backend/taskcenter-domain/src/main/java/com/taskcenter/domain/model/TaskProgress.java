package com.taskcenter.domain.model;

import com.taskcenter.domain.enums.TaskStatus;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.springframework.data.annotation.Id;
import org.springframework.data.neo4j.core.schema.Node;
import org.springframework.data.neo4j.core.schema.Property;

import java.time.LocalDateTime;

/**
 * 任务进度记录（Neo4j 图节点）
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Node("TaskProgress")
public class TaskProgress {
    /**
     * 主键ID
     */
    @Id
    private String id;

    /**
     * 任务ID
     */
    @Property("taskId")
    private String taskId;

    /**
     * 上报人ID
     */
    @Property("reportedBy")
    private String reportedBy;

    /**
     * 上报人姓名
     */
    @Property("reporterName")
    private String reporterName;

    /**
     * 进度百分比 (0-100)
     */
    @Property("progressPercentage")
    private Integer progressPercentage;

    /**
     * 工作内容描述
     */
    @Property("workDescription")
    private String workDescription;

    /**
     * 当前状态
     */
    @Property("status")
    private TaskStatus status;

    /**
     * 上报时间
     */
    @Property("reportedAt")
    private LocalDateTime reportedAt;
}
