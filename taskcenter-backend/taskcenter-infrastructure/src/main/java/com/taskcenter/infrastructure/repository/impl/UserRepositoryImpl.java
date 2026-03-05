package com.taskcenter.infrastructure.repository.impl;

import com.taskcenter.domain.enums.UserRole;
import com.taskcenter.domain.model.User;
import com.taskcenter.domain.repository.UserRepositoryCustom;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.neo4j.core.Neo4jClient;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;
import java.time.ZonedDateTime;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * User Repository 自定义实现
 */
@Slf4j
@Component
public class UserRepositoryImpl implements UserRepositoryCustom {

    private final Neo4jClient neo4jClient;

    public UserRepositoryImpl(Neo4jClient neo4jClient) {
        this.neo4jClient = neo4jClient;
    }

    @Override
    public Optional<User> findByUserId(String userId) {
        String cypher = "MATCH (u:User {userId: $userId}) RETURN u.userId AS userId, u.username AS username, u.password AS password, u.role AS role, u.level AS level, u.capabilities AS capabilities, u.status AS status, u.createdAt AS createdAt, u.updatedAt AS updatedAt";
        List<User> users = neo4jClient.query(cypher)
                .bind(userId).to("userId")
                .fetch()
                .all()
                .stream()
                .map(this::mapToUser)
                .toList();
        return users.isEmpty() ? Optional.empty() : Optional.of(users.get(0));
    }

    @Override
    public Optional<User> findByUsername(String username) {
        String cypher = "MATCH (u:User {username: $username}) RETURN u.userId AS userId, u.username AS username, u.password AS password, u.role AS role, u.level AS level, u.capabilities AS capabilities, u.status AS status, u.createdAt AS createdAt, u.updatedAt AS updatedAt";
        List<User> users = neo4jClient.query(cypher)
                .bind(username).to("username")
                .fetch()
                .all()
                .stream()
                .map(this::mapToUser)
                .toList();
        return users.isEmpty() ? Optional.empty() : Optional.of(users.get(0));
    }

    @Override
    public List<User> findByRole(String role) {
        String cypher = "MATCH (u:User {role: $role}) RETURN u.userId AS userId, u.username AS username, u.password AS password, u.role AS role, u.level AS level, u.capabilities AS capabilities, u.status AS status, u.createdAt AS createdAt, u.updatedAt AS updatedAt ORDER BY u.userId";
        return neo4jClient.query(cypher)
                .bind(role).to("role")
                .fetch()
                .all()
                .stream()
                .map(this::mapToUser)
                .toList();
    }

    @Override
    public List<User> findAllUsers() {
        String cypher = "MATCH (u:User) RETURN u.userId AS userId, u.username AS username, u.password AS password, u.role AS role, u.level AS level, u.capabilities AS capabilities, u.status AS status, u.createdAt AS createdAt, u.updatedAt AS updatedAt ORDER BY u.role, u.userId";
        return neo4jClient.query(cypher)
                .fetch()
                .all()
                .stream()
                .map(this::mapToUser)
                .toList();
    }

    @SuppressWarnings("unchecked")
    private User mapToUser(Map<String, Object> record) {
        return User.builder()
                .userId((String) record.get("userId"))
                .username((String) record.get("username"))
                .password((String) record.get("password"))
                .role(parseRole((String) record.get("role")))
                .level(record.get("level") != null ? ((Number) record.get("level")).intValue() : null)
                .capabilities(record.get("capabilities") != null ? (List<String>) record.get("capabilities") : new ArrayList<>())
                .status((String) record.get("status"))
                .createdAt(convertToLocalDateTime(record.get("createdAt")))
                .updatedAt(convertToLocalDateTime(record.get("updatedAt")))
                .build();
    }

    private LocalDateTime convertToLocalDateTime(Object temporal) {
        if (temporal == null) {
            return null;
        }
        if (temporal instanceof ZonedDateTime) {
            return ((ZonedDateTime) temporal).withZoneSameInstant(ZoneId.systemDefault()).toLocalDateTime();
        }
        if (temporal instanceof LocalDateTime) {
            return (LocalDateTime) temporal;
        }
        return null;
    }

    private UserRole parseRole(String role) {
        if (role == null || role.isEmpty()) {
            return null;
        }
        try {
            return UserRole.valueOf(role);
        } catch (IllegalArgumentException e) {
            log.warn("Unknown role: {}", role);
            return null;
        }
    }
}
