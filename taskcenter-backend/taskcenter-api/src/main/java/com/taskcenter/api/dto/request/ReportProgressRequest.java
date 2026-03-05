package com.taskcenter.api.dto.request;

import com.taskcenter.domain.enums.TaskStatus;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 上报进度请求
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ReportProgressRequest {
    private String taskId;
    private String reporterId;
    private Integer progressPercentage;
    private String workDescription;
    private TaskStatus status;
}
