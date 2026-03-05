package com.taskcenter.service;

import com.taskcenter.common.exception.BusinessException;
import com.taskcenter.common.util.IdGenerator;
import com.taskcenter.domain.enums.UserRole;
import com.taskcenter.domain.model.User;
import com.taskcenter.domain.repository.UserRepository;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.neo4j.core.Neo4jClient;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * 用户服务
 *
 * 注意：所有方法必须使用业务 ID（userId），禁止使用 Neo4j 内部 ID
 */
@Slf4j
@Service
public class UserService {

    private final UserRepository userRepository;
    private final Neo4jClient neo4jClient;

    public UserService(UserRepository userRepository, Neo4jClient neo4jClient) {
        this.userRepository = userRepository;
        this.neo4jClient = neo4jClient;
    }

    /**
     * 创建用户（使用雪花算法生成业务 ID）
     */
    public User createUser(String username, String password, UserRole role, List<String> capabilities) {
        // 生成业务 ID（雪花算法）
        String userId = IdGenerator.generateIdAsString();

        // 检查用户ID是否已存在
        if (userRepository.existsByUserId(userId)) {
            throw new BusinessException("用户ID已存在: " + userId);
        }

        User user = User.builder()
                .userId(userId)                          // 业务主键（雪花算法）
                .username(username)
                .password(password) // 实际应用中应该加密
                .role(role)
                .capabilities(capabilities != null ? capabilities : new ArrayList<>())
                .status("ACTIVE")
                .createdAt(LocalDateTime.now())
                .updatedAt(LocalDateTime.now())
                .build();

        User savedUser = userRepository.save(user);

        log.info("创建用户: userId={}, username={}, role={}", userId, username, role);

        return savedUser;
    }

    /**
     * 根据业务 ID 查询用户
     */
    public User getUserById(String userId) {
        return userRepository.findByUserId(userId)
                .orElseThrow(() -> new BusinessException("用户不存在: " + userId));
    }

    /**
     * 根据业务 ID 查询用户（别名方法，向后兼容）
     */
    public User getUserByUserId(String userId) {
        return getUserById(userId);
    }

    /**
     * 根据用户名查询
     */
    public User getUserByUsername(String username) {
        return userRepository.findByUsername(username)
                .orElseThrow(() -> new BusinessException("用户不存在: " + username));
    }

    /**
     * 查询所有用户
     */
    public List<User> getAllUsers() {
        return userRepository.findAllUsers();
    }

    /**
     * 根据角色查询用户
     */
    public List<User> getUsersByRole(UserRole role) {
        return userRepository.findByRole(role.name());
    }

    /**
     * 更新用户信息（使用业务 ID）
     */
    public User updateUser(String userId, String username, List<String> capabilities) {
        User user = userRepository.findByUserId(userId)
                .orElseThrow(() -> new BusinessException("用户不存在: " + userId));

        if (username != null && !username.isBlank()) {
            user.setUsername(username);
        }

        if (capabilities != null) {
            user.setCapabilities(capabilities);
        }

        user.setUpdatedAt(LocalDateTime.now());

        return userRepository.save(user);
    }

    /**
     * 删除用户（使用业务 ID）
     */
    public void deleteUser(String userId) {
        User user = userRepository.findByUserId(userId)
                .orElseThrow(() -> new BusinessException("用户不存在: " + userId));

        // 使用 Neo4j 内部 ID 删除（Spring Data Neo4j 要求）
        // 注意：这里使用 getId() 是因为 Neo4jRepository 的 deleteById 需要内部 ID
        // 但业务逻辑判断使用的是业务 ID
        userRepository.delete(user);

        log.info("删除用户: userId={}", userId);
    }

    /**
     * 模拟登录（切换角色）
     */
    public User switchRole(String userId) {
        return getUserById(userId);
    }

    /**
     * 获取组织架构图数据
     */
    public Map<String, Object> getOrganizationChartData() {
        // 查询所有用户节点（使用业务ID）
        String userQuery = "MATCH (u:User) RETURN u.userId AS userId, u.username AS name, u.role AS role, u.level AS level, u.capabilities AS capabilities ORDER BY u.level, u.userId";
        List<Map<String, Object>> users = new ArrayList<>(neo4jClient.query(userQuery)
                .fetch()
                .all());

        // 查询所有管理关系（使用业务ID）
        String linkQuery = "MATCH (subordinate:User)-[:MANAGED_BY]->(manager:User) RETURN manager.userId AS source, subordinate.userId AS target";
        List<Map<String, Object>> links = new ArrayList<>(neo4jClient.query(linkQuery)
                .fetch()
                .all());

        return Map.of(
                "nodes", users,
                "links", links
        );
    }
}
