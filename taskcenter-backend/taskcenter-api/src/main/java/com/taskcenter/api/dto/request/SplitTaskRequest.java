package com.taskcenter.api.dto.request;

import com.taskcenter.domain.enums.ExecutionMode;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

/**
 * 拆解任务请求
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class SplitTaskRequest {
    private String parentTaskId;
    private List<SubTaskDef> subTasks;
    private ExecutionMode executionMode;
    private String operatorId;
    private String operatorName;
    private String splitMode;  // 拆解模式：sibling-兄弟任务, hierarchical-层级任务

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class SubTaskDef {
        private String title;
        private String description;
        private String relationship;  // 与父任务的关系描述，如"UI设计"、"后端API"等
    }
}
