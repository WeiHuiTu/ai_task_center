package com.taskcenter.api.health;

import org.neo4j.driver.Driver;
import org.neo4j.driver.Record;
import org.neo4j.driver.Result;
import org.neo4j.driver.Session;
import org.springframework.boot.actuate.health.Health;
import org.springframework.boot.actuate.health.HealthIndicator;
import org.springframework.stereotype.Component;

import java.util.HashMap;
import java.util.Map;

/**
 * Neo4j 健康检查指示器
 * 用于检查 Neo4j 数据库连接状态和基本信息
 */
@Component
public class Neo4jHealthIndicator implements HealthIndicator {

    private final Driver neo4jDriver;

    public Neo4jHealthIndicator(Driver neo4jDriver) {
        this.neo4jDriver = neo4jDriver;
    }

    @Override
    public Health health() {
        try (Session session = neo4jDriver.session()) {
            // 执行简单的查询来验证连接
            Result result = session.run("RETURN 1 AS num");

            if (result.hasNext()) {
                Record record = result.next();
                int num = record.get("num").asInt();

                // 获取 Neo4j 版本信息
                Result versionResult = session.run("CALL dbms.components() YIELD name, versions, edition RETURN versions[0] AS version");
                String version = "unknown";
                if (versionResult.hasNext()) {
                    version = versionResult.next().get("version").asString();
                }

                // 获取数据库统计信息
                Map<String, Object> details = new HashMap<>();
                details.put("database", "neo4j");
                details.put("version", version);
                details.put("testQueryResult", num);
                details.put("status", "connected");

                // 获取节点和关系统计
                Result statsResult = session.run(
                    "MATCH (n) RETURN count(n) AS nodeCount"
                );
                if (statsResult.hasNext()) {
                    long nodeCount = statsResult.next().get("nodeCount").asLong();
                    details.put("nodeCount", nodeCount);
                }

                Result relationResult = session.run(
                    "MATCH ()-[r]->() RETURN count(r) AS relationCount"
                );
                if (relationResult.hasNext()) {
                    long relationCount = relationResult.next().get("relationCount").asLong();
                    details.put("relationCount", relationCount);
                }

                return Health.up()
                    .withDetails(details)
                    .build();
            } else {
                return Health.down()
                    .withDetail("reason", "Query returned no results")
                    .build();
            }
        } catch (Exception e) {
            return Health.down()
                .withDetail("error", e.getClass().getSimpleName())
                .withDetail("message", e.getMessage())
                .build();
        }
    }
}
