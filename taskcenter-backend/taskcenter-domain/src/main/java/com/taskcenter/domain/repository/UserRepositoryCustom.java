package com.taskcenter.domain.repository;

import com.taskcenter.domain.model.User;
import java.util.List;
import java.util.Optional;

/**
 * User Repository 自定义接口
 *
 * 注意：所有查询方法必须基于业务 ID（userId），而不是 Neo4j 内部 ID
 */
public interface UserRepositoryCustom {
    Optional<User> findByUserId(String userId);
    Optional<User> findByUsername(String username);
    List<User> findByRole(String role);
    List<User> findAllUsers();
}
