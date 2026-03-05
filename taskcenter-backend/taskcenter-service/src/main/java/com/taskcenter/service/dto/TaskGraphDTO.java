package com.taskcenter.service.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.ArrayList;
import java.util.List;

/**
 * 任务图数据DTO（图论格式：节点+链接）
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class TaskGraphDTO {
    /**
     * 节点列表
     */
    @Builder.Default
    private List<TaskGraphNodeDTO> nodes = new ArrayList<>();

    /**
     * 链接列表（关系）
     */
    @Builder.Default
    private List<TaskGraphLinkDTO> links = new ArrayList<>();

    /**
     * 任务节点DTO
     */
    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class TaskGraphNodeDTO {
        /**
         * 任务业务ID（使用业务ID）
         */
        private String taskId;

        /**
         * 任务编号
         */
        private String taskCode;

        /**
         * 任务标题
         */
        private String title;

        /**
         * 任务描述
         */
        private String description;

        /**
         * 父任务ID
         */
        private String parentId;

        /**
         * 创建人
         */
        private String createdBy;

        /**
         * 当前执行人
         */
        private String currentAssignee;

        /**
         * 执行模式
         */
        private String executionMode;

        /**
         * 任务状态
         */
        private String status;

        /**
         * 进度百分比
         */
        private Integer progressPercentage;

        /**
         * 子任务完成数量
         */
        private Integer completedChildCount;

        /**
         * 子任务总数
         */
        private Integer totalChildCount;
    }

    /**
     * 任务关系链接DTO
     */
    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class TaskGraphLinkDTO {
        /**
         * 源节点ID（父任务业务ID）
         */
        private String source;

        /**
         * 目标节点ID（子任务业务ID）
         */
        private String target;

        /**
         * 关系类型
         * PARENT_OF: 父子关系
         */
        private String relation;

        /**
         * 关系描述（已废弃，使用 relationship）
         */
        @Deprecated
        private String label;

        /**
         * 与父任务的关系描述（如：UI设计、后端API、前端开发等）
         */
        private String relationship;
    }
}
