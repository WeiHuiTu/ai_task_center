package com.taskcenter.api.dto.request;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 交接任务请求
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class TransferTaskRequest {
    private String taskId;
    private String toWorkerId;
    private String reason;
    private boolean resetProgress;
    private String agentId;
    private String agentName;
}
