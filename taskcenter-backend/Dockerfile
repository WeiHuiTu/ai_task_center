# 多阶段构建 - 后端 Dockerfile

# 阶段1: 构建阶段
FROM maven:3.9-eclipse-temurin-17 AS builder

WORKDIR /app

# 复制 pom.xml 并下载依赖（利用 Docker 缓存）
COPY pom.xml .
COPY taskcenter-common/pom.xml taskcenter-common/
COPY taskcenter-domain/pom.xml taskcenter-domain/
COPY taskcenter-infrastructure/pom.xml taskcenter-infrastructure/
COPY taskcenter-service/pom.xml taskcenter-service/
COPY taskcenter-api/pom.xml taskcenter-api/

RUN mvn dependency:go-offline -B

# 复制源代码
COPY taskcenter-common/src taskcenter-common/src
COPY taskcenter-domain/src taskcenter-domain/src
COPY taskcenter-infrastructure/src taskcenter-infrastructure/src
COPY taskcenter-service/src taskcenter-service/src
COPY taskcenter-api/src taskcenter-api/src

# 构建
RUN mvn clean package -DskipTests

# 阶段2: 运行阶段
FROM eclipse-temurin:17-jre-alpine

WORKDIR /app

# 安装 curl 用于健康检查
RUN apk add --no-cache curl

# 复制构建产物
COPY --from=builder /app/taskcenter-api/target/taskcenter-api-*.jar app.jar

# 暴露端口
EXPOSE 8080

# 健康检查
HEALTHCHECK --interval=30s --timeout=3s --start-period=60s --retries=3 \
    CMD curl -f http://localhost:8080/actuator/health || exit 1

# 启动应用
ENTRYPOINT ["java", "-jar", "app.jar"]
