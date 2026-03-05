package com.taskcenter.service.dto;

import com.taskcenter.domain.enums.TaskStatus;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.Map;

/**
 * 任务树概要DTO（Service层）
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class TaskTreeSummaryDTO {
    /**
     * 根任务信息
     */
    private TaskTreeDTO rootTask;

    /**
     * 总任务数（包含所有层级）
     */
    private Integer totalTasks;

    /**
     * 各状态任务统计
     */
    private Map<TaskStatus, Integer> statusStats;

    /**
     * 整体进度
     */
    private Integer overallProgress;

    /**
     * 是否全部完成
     */
    private Boolean allCompleted;

    /**
     * 层级统计
     */
    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class LevelStats {
        /**
         * 该层级任务总数
         */
        private Integer total;

        /**
         * 该层级已完成任务数
         */
        private Integer completed;

        /**
         * 该层级完成率
         */
        private Double completionRate;
    }
}
