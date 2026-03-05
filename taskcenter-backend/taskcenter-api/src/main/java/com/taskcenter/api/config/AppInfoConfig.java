package com.taskcenter.api.config;

import org.springframework.boot.info.BuildProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.util.HashMap;
import java.util.Map;

/**
 * 应用信息配置
 * 为 Actuator info 端点提供应用元数据
 */
@Configuration
public class AppInfoConfig {

    /**
     * 应用信息
     */
    @Bean
    public Map<String, Object> appInfo() {
        Map<String, Object> info = new HashMap<>();
        info.put("name", "TaskCenter");
        info.put("description", "AI研发团队协作平台");
        info.put("version", "1.0.0");
        info.put("author", "TaskCenter Team");

        Map<String, String> techStack = new HashMap<>();
        techStack.put("backend", "Spring Boot 3.2.0");
        techStack.put("database", "Neo4j 5.15");
        techStack.put("java", "Java 17");
        info.put("techStack", techStack);

        return info;
    }
}
