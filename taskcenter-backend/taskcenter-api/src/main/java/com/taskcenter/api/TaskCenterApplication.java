package com.taskcenter.api;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.data.neo4j.repository.config.EnableNeo4jRepositories;

/**
 * 应用启动类
 */
@SpringBootApplication(scanBasePackages = "com.taskcenter")
@EnableNeo4jRepositories(basePackages = "com.taskcenter.domain.repository")
public class TaskCenterApplication {

    public static void main(String[] args) {
        SpringApplication.run(TaskCenterApplication.class, args);
    }
}
