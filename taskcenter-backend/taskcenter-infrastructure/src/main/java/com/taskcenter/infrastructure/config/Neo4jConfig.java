package com.taskcenter.infrastructure.config;

import org.springframework.boot.autoconfigure.domain.EntityScan;
import org.springframework.context.annotation.Configuration;
import org.springframework.data.neo4j.repository.config.EnableNeo4jRepositories;
import org.springframework.transaction.annotation.EnableTransactionManagement;

/**
 * Neo4j 配置类
 */
@Configuration
@EnableNeo4jRepositories(basePackages = "com.taskcenter.infrastructure.repository")
@EnableTransactionManagement
@EntityScan(basePackages = "com.taskcenter.domain.model")
public class Neo4jConfig {
    // Neo4j Client 和 Driver 由 Spring Boot 自动配置
}
