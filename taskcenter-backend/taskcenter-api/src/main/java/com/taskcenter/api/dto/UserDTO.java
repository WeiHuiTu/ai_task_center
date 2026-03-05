package com.taskcenter.api.dto;

import com.taskcenter.domain.enums.UserRole;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;
import java.util.List;

/**
 * 用户DTO
 *
 * 注意：所有ID字段均使用业务ID（雪花算法生成），禁止使用Neo4j内部ID
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class UserDTO {
    /**
     * 用户业务ID（雪花算法生成）
     */
    private String userId;

    private String username;
    private UserRole role;
    private Integer level;

    /**
     * 上级经理业务ID
     */
    private String managerId;

    private List<String> capabilities;
    private String status;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
