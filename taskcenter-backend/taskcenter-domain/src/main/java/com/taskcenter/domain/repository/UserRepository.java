package com.taskcenter.domain.repository;

import com.taskcenter.domain.model.User;
import com.taskcenter.domain.enums.UserRole;
import org.springframework.data.neo4j.repository.Neo4jRepository;

import java.util.List;
import java.util.Optional;

/**
 * 用户仓储接口
 *
 * 注意：所有查询方法必须基于业务 ID（userId），而不是 Neo4j 内部 ID
 */
public interface UserRepository extends Neo4jRepository<User, String>, UserRepositoryCustom {

    // ==================== 基于业务 ID 的查询 ====================

    /**
     * 根据业务 ID 查询用户
     */
    Optional<User> findByUserId(String userId);

    /**
     * 根据用户名查询
     */
    Optional<User> findByUsername(String username);

    /**
     * 检查业务 ID 是否存在
     */
    boolean existsByUserId(String userId);

    /**
     * 检查用户名是否存在
     */
    boolean existsByUsername(String username);

    // ==================== 基于角色的查询 ====================

    /**
     * 根据角色查询用户
     */
    List<User> findByRole(String role);

    /**
     * 查询所有用户
     */
    List<User> findAllUsers();

    // ==================== 统计查询 ====================

    /**
     * 根据角色统计用户数量
     */
    long countByRole(UserRole role);
}
