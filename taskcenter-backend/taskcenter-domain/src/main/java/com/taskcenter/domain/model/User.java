package com.taskcenter.domain.model;

import com.fasterxml.jackson.annotation.JsonIgnore;
import com.taskcenter.domain.enums.UserRole;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.springframework.data.annotation.Id;
import org.springframework.data.neo4j.core.schema.Node;
import org.springframework.data.neo4j.core.schema.Property;
import org.springframework.data.neo4j.core.schema.Relationship;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/**
 * 用户领域模型（Neo4j 图节点）
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Node("User")
public class User {
    /**
     * Neo4j 内部节点ID（仅框架使用，业务代码禁止使用）
     */
    @Id
    @JsonIgnore
    private String id;

    /**
     * 用户ID - 唯一标识
     */
    @Property("userId")
    private String userId;

    /**
     * 用户名
     */
    @Property("username")
    private String username;

    /**
     * 密码（暂不实现认证，预留字段）
     */
    @Property("password")
    private String password;

    /**
     * 用户角色
     */
    @Property("role")
    private UserRole role;

    /**
     * 层级（1-人类/Boss，2-管理层/Manager，3-开发层/Worker）
     */
    @Property("level")
    private Integer level;

    /**
     * 用户技能（工人角色时使用）
     */
    @Builder.Default
    @Property("capabilities")
    private List<String> capabilities = new ArrayList<>();

    /**
     * 用户状态
     */
    @Builder.Default
    @Property("status")
    private String status = "ACTIVE";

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

    // ==================== Neo4j 图关系 ====================

    /**
     * 上级经理关系（MANAGED_BY）
     */
    @JsonIgnore
    @Relationship(type = "MANAGED_BY", direction = Relationship.Direction.OUTGOING)
    private User manager;

    /**
     * 下属列表关系（MANAGES）
     */
    @JsonIgnore
    @Relationship(type = "MANAGES", direction = Relationship.Direction.OUTGOING)
    private List<User> subordinates;

    /**
     * 被分配的任务关系（ASSIGNED_TO - INCOMING）
     */
    @JsonIgnore
    @Relationship(type = "ASSIGNED_TO", direction = Relationship.Direction.INCOMING)
    private List<Task> assignedTasks;
}
