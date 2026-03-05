# CLAUDE.md

This file provides guidance to Claude Code (claude.ai/code) when working with code in this repository.

## 项目概述

AI研发团队（TaskCenter）是一个支持任务拆解、流转和追踪的多角色协作平台。采用前后端分离架构，后端使用 Spring Boot + Neo4j，前端使用 Vue 3 + Element Plus。系统支持人类用户与 AI Agent 协作，Agent 可通过技能系统执行特定技术栈的任务。

## 开发命令

### Docker 部署（推荐）

```bash
# 完整部署（Neo4j + 后端 + 前端）
docker-compose up -d

# 访问地址
# 前端: http://localhost:8181
# 后端 API: http://localhost:8180
# Neo4j Browser: http://localhost:17474

# 查看日志
docker-compose logs -f

# 重新构建
docker-compose up -d --build

# 停止服务
docker-compose down
```

**注意**：`docker-compose.dev.yml` 已过时（引用了 MongoDB），请直接使用完整部署或在本地运行所有服务。

### 本地开发

**后端 (taskcenter-backend/)**:
```bash
# 编译整个项目（从根目录执行）
cd taskcenter-backend
mvn clean install

# 运行后端服务（从 API 模块执行）
cd taskcenter-api
mvn spring-boot:run

# 跳过测试编译（开发时）
mvn clean install -DskipTests

# 查看依赖树
mvn dependency:tree

# 后端默认运行在 http://localhost:8080
# Actuator 健康检查: http://localhost:8080/actuator/health
```

**前端 (taskcenter-frontend/)**:
```bash
npm install              # 安装依赖
npm run dev             # 开发服务器（端口 3000）
npm run build           # 生产构建
npm run preview         # 预览生产构建

# 前端开发服务器运行在 http://localhost:3000
# 开发时代理 /api 到 http://localhost:8080
```

**Neo4j**（本地开发时）:
```bash
# Docker
docker run -p 7474:7474 -p 7687:7687 \
  -e NEO4J_AUTH=neo4j/neo4j123 \
  neo4j:5.15-community

# Neo4j Browser: http://localhost:7474
# Bolt 连接: bolt://localhost:7687
```

## 架构概览

### 后端分层架构 (DDD)

后端采用领域驱动设计，分为五个模块：

1. **taskcenter-api** - API 接口层
   - REST 控制器：`TaskController`、`UserController`
   - 请求/响应 DTO（Request/Response）
   - 统一异常处理和响应封装

2. **taskcenter-service** - 业务逻辑层
   - **核心服务**：
     - `TaskService` - 任务 CRUD 和查询
     - `UserService` - 用户管理和角色切换
   - **专门服务**（按职责分离）：
     - `TaskStateTransitionService` - 任务状态流转
     - `TaskSplitService` - 任务拆解逻辑
     - `TaskAssignmentService` - 任务分配
     - `TaskTransferService` - 任务转移
     - `ProgressAggregationService` - 进度聚合

3. **taskcenter-domain** - 领域模型层
   - 实体：`Task`、`User`、`TaskLog`、`TaskProgress`
   - 枚举：`TaskStatus`、`UserRole`、`ExecutionMode`、`LogAction`
   - Repository 接口定义
   - DTO（数据传输对象）：
     - `TaskTreeDTO` - 任务树结构数据
     - `TaskTreeSummaryDTO` - 任务树汇总数据
     - `TaskGraphDTO` - 任务图数据

4. **taskcenter-infrastructure** - 基础设施层
   - Neo4j Repository 实现
   - 数据访问具体实现

5. **taskcenter-common** - 公共组件
   - 通用工具类
   - 常量定义

### 前端架构

- **Vue 3 Composition API** - 组件使用 `<script setup>` 语法
- **Pinia** - 状态管理（`src/store/modules/user.js`、`task.js`）
  - `user.js` - 用户状态（当前用户、角色切换）
  - `task.js` - 任务状态（任务列表、任务详情）
- **Vue Router** - 路由配置（`src/router/index.js`）
- **Element Plus** - UI 组件库
- **AntV G6** - 图可视化库，用于任务树和组织架构图的可视化展示
- **ECharts** - 数据可视化库，用于统计图表展示
- **Axios** - HTTP 客户端（`src/api/task.js`、`user.js`）
- **Vite** - 开发服务器和构建工具
  - 路径别名：`@` 指向 `src` 目录
  - 开发时代理 `/api` 到 `http://localhost:8080`
  - 生产构建通过 Nginx 提供，代理 `/api` 到后端容器

### 前端组件结构

**视图页面** (`src/views/`)：
- `TaskList.vue` - 任务列表（支持按角色筛选）
- `TaskCreate.vue` - 创建根任务（Boss 角色）
- `TaskSplit.vue` - 拆解任务（Manager 角色）
- `TaskAssign.vue` - 分配任务（Manager 角色）
- `TaskDetail.vue` - 任务详情
- `ProgressReport.vue` - 上报进度（Worker 角色）
- `TaskTreeSummary.vue` - 任务树汇总视图
- `UserList.vue` - 用户列表

**公共组件** (`src/components/`)：
- `TaskTreeChartG6.vue` - 基于 G6 的任务树可视化组件
- `TaskTreeChart.vue` - 基于 ECharts 的任务树可视化组件
- `OrganizationChartG6.vue` - 基于 G6 的组织架构图组件
- `OrganizationChart.vue` - 基于 ECharts 的组织架构图组件

### Agent 技能系统

系统支持多种 Agent 角色，每个 Agent 具有特定技能：

**技术总监** - tech-director
- 负责技术架构、系统设计、数据库管理、技术选型

**质量与运维经理** - qa-ops-manager
- 负责质量保证和运维管理，管理测试工程师和部署运维工程师

**需求经理** - requirement-manager
- 负责需求分析、产品规划和用户体验设计

**开发工程师**：
- java-dev - Java 后端开发
- go-dev - Go 后端开发和微服务
- python-dev - Python 后端开发和 AI 功能
- web-dev - Web 前端开发（Vue 3）
- android-dev - Android 应用开发
- ios-dev - iOS 应用开发
- harmonyos-dev - 鸿蒙应用开发

**测试与运维**：
- qa-engineer - 软件测试和质量保证
- devops-engineer - 系统部署和运维

## 核心业务概念

### 任务层级结构

- 支持最多 3 层任务拆解（通过 `level` 字段控制）
- `parentId` 维护父子关系
- `path` 字段记录完整树路径（如 `/root/task1/subtask1`）
- 根任务的 `parentId` 为 null

### 任务状态流转

```
DRAFT → READY → IN_PROGRESS → COMPLETED
                     ↓
                 CANCELLED
```

状态转换规则（由 `TaskStateTransitionService` 控制）：
- **创建任务 → DRAFT**：初始状态
- **DRAFT → READY**：任务创建后自动进入，表示可以开始拆解和分配
- **READY → IN_PROGRESS**：分配给工人后自动进入，表示任务正在执行
- **IN_PROGRESS → COMPLETED**：进度达 100% 后自动进入，表示任务已完成
- **任意状态 → CANCELLED**：任务可随时取消

**状态约束**：
- 已取消的任务不能恢复到其他状态
- 已完成的任务不能再次修改
- 只有 READY 或 IN_PROGRESS 状态的任务可以转移给其他工人
- 只有 IN_PROGRESS 状态的任务可以上报进度

### 进度聚合机制

由 `ProgressAggregationService` 实现：
- 子任务进度更新时，自动向上聚合到父任务
- 父任务进度 = 所有子任务进度的加权平均值
- 所有子任务完成后，父任务自动完成
- 聚合操作会级联触发所有祖先任务更新

### 执行模式

- **并行（PARALLEL）**：子任务可同时执行，由 `TaskSplitService` 设置
- **串行（SERIAL）**：子任务按顺序执行，前一个完成后才能开始下一个

### 用户角色权限

1. **Boss（老板）**
   - 创建根任务
   - 管理所有用户

2. **Manager（经理）**
   - 拆解任务（将任务拆分为子任务）
   - 分配任务（将任务分配给工程师）

3. **Worker（工程师）**
   - 查看分配给自己的任务
   - 上报任务进度
   - 转移任务给其他工程师

### 并发控制

- 使用乐观锁机制（`version` 字段）防止并发更新冲突
- 更新任务时必须传入正确的 version 值
- 冲突时会抛出 `OptimisticLockingFailureException`
- 所有任务更新操作都需要处理版本冲突

## API 端点

### 任务管理

- `POST /api/tasks/create` - 创建根任务
- `POST /api/tasks/split` - 拆解任务为子任务
- `POST /api/tasks/assign` - 分配任务给工人
- `POST /api/tasks/progress` - 上报任务进度
- `POST /api/tasks/transfer` - 转移任务给其他工人
- `GET /api/tasks/{id}` - 查询任务详情
- `GET /api/tasks/{id}/tree` - 查询任务树结构
- `GET /api/tasks/root` - 查询所有根任务
- `GET /api/tasks/by-role/{userId}` - 根据用户角色查询任务

### 用户管理

- `POST /api/users/create` - 创建用户
- `GET /api/users/all` - 查询所有用户
- `GET /api/users/by-role/{role}` - 根据角色查询用户
- `POST /api/users/switch-role` - 切换当前用户角色

### 健康检查与监控

- `GET /actuator/health` - 应用健康状态
  - 返回 `{"status":"UP"}` 表示服务正常
  - Docker 健康检查依赖此端点
  - 后端服务启动后约 90 秒内通过健康检查

## 数据库模型

### Task 节点
```java
@Node("Task")
class Task {
    // ========== Neo4j 框架使用（业务代码禁止使用）==========
    @Id
    private Long id;         // Neo4j 内部节点 ID，仅框架使用

    // ========== 业务主键（雪花算法生成）==========
    @Property("taskId")
    private String taskId;   // 业务主键，所有业务操作使用此 ID

    // ========== 业务属性 ==========
    private String taskCode;         // 任务编号
    private String title;            // 标题
    private String description;      // 描述
    private String parentId;         // 父任务 ID（业务 ID）
    private Integer level;           // 层级（1-3）
    private String path;             // 树路径
    private TaskStatus status;       // 状态
    private Integer progressPercentage; // 进度百分比
    private ExecutionMode executionMode; // 执行模式
    private Long version;            // 乐观锁版本号
    // ... 时间戳字段
}
```

### User 节点
```java
@Node("User")
class User {
    // ========== Neo4j 框架使用（业务代码禁止使用）==========
    @Id
    private String id;        // Neo4j 内部节点 ID，仅框架使用

    // ========== 业务主键（雪花算法生成）==========
    @Property("userId")
    private String userId;    // 业务主键，所有业务操作使用此 ID

    // ========== 业务属性 ==========
    private String username;         // 用户名
    private String password;         // 密码
    private UserRole role;           // 角色
    private List<String> capabilities; // 技能列表
    // ... 时间戳字段
}
```

### 关系类型
- **PARENT_OF**: Task → Task（父子任务关系）
  - 从父任务指向子任务
  - 用于查询任务树和子任务列表
  - 拆解任务时创建此关系
- **ASSIGNED_TO**: Task → User（任务分配给用户）
  - 从任务指向被分配的用户
  - 用于查询用户的任务列表
  - 分配任务时创建此关系
- **MANAGED_BY**: User → User（被管理关系）
  - 从下属指向管理者
  - 用于构建组织架构树
- **MANAGES**: User → User（管理关系）
  - 从管理者指向下属
  - 与 MANAGED_BY 互为反向关系

## 重要文件位置

**后端配置**：
- `taskcenter-backend/taskcenter-api/src/main/resources/application.yml` - Spring Boot 配置
  - Neo4j 连接配置（支持本地和 Docker 环境）
  - Server 端口配置（默认 8080）
- `taskcenter-backend/pom.xml` - Maven 父 POM
  - Spring Boot 3.2.0
  - Java 17
  - Neo4j 5.15
  - Maven 多模块依赖管理
- `taskcenter-backend/Dockerfile` - 后端 Docker 镜像构建
  - 多阶段构建（编译 + 运行）
  - 使用 Spring Boot 分层 JAR 优化镜像大小
- `taskcenter-backend/taskcenter-common/src/main/java/com/taskcenter/common/util/IdGenerator.java` - **ID 生成器（需改造为雪花算法）**

**前端配置**：
- `taskcenter-frontend/vite.config.js` - Vite 配置（代理设置）
- `taskcenter-frontend/package.json` - NPM 依赖
- `taskcenter-frontend/Dockerfile` - 前端 Docker 镜像构建
- `taskcenter-frontend/nginx.conf` - Nginx 配置（生产环境）

**Docker 配置**：
- `docker-compose.yml` - 完整部署配置
- `init-neo4j.cypher` - Neo4j 初始化脚本（创建测试用户）

## Neo4j 图数据库开发提示

### Cypher 查询模式
- **查找节点的业务 ID**：使用 `MATCH (t:Task {taskId: 'xxx'})` 而不是 Neo4j 的内部 ID
- **遍历任务树**：使用 `MATCH path = (root:Task {taskId: 'xxx'})-[:PARENT_OF*]->(descendant:Task)`
- **查找用户的任务**：`MATCH (u:User {userId: 'xxx'})<-[:ASSIGNED_TO]-(t:Task)`
- **查询组织架构**：`MATCH (manager:User {userId: 'xxx'})-[:MANAGES*]->(subordinate:User)`

### 图数据库性能优化
- 为经常查询的业务 ID 创建索引：`CREATE INDEX task_taskId FOR (t:Task) ON (t.taskId)`
- 为关系类型创建索引以加速遍历
- 避免深度遍历（超过 3 层），本系统限制任务层级为 3
- 使用 `PROFILE` 分析查询性能

### Spring Data Neo4j 注意事项
- `@Id` 字段由 Neo4j 自动生成，仅用于框架内部
- 自定义查询使用 `@Query` 注解编写 Cypher 语句
- Repository 方法返回自定义 DTO 时使用 `@QueryMapping`

## 开发注意事项

### ⚠️ 重要架构约束：ID 策略

**禁止使用 Neo4j 的原生 ID**，这是项目的核心架构约束：

1. **业务 ID 必须使用雪花算法生成**
   - 所有实体的业务主键（如 `taskId`、`userId`）必须使用雪花算法生成
   - 使用 `IdGenerator.generateId()` 生成 64 位长整型业务 ID
   - 雪花 ID 格式：`时间戳(41位) + 机器ID(10位) + 序列号(12位)`

2. **Neo4j 内部 ID 的处理**
   - 实体的 `@Id` 字段（Neo4j 内部 ID）仅用于 Spring Data Neo4j 框架内部
   - **绝对不能**在业务逻辑、API 接口、前后端交互中使用 `@Id` 字段
   - 所有增删改查操作必须基于业务 ID（`taskId`、`userId` 等）

3. **当前待修复问题**
   - `Task` 实体：`@Id private Long id;` 不应被业务代码使用，应使用 `taskId` 字段
   - `User` 实体：`@Id private String id;` 不应被业务代码使用，应使用 `userId` 字段
   - 现有的 `IdGenerator` 需要改造为真正的雪花算法实现

### 后端开发

- Service 层按职责分离，修改业务逻辑时找到对应的服务类
- 所有任务操作都必须考虑乐观锁冲突（`version` 字段）
- 进度聚合会级联触发父任务更新，注意性能影响
- 任务拆解不能超过 3 层（由 `level` 字段控制）
- 串行模式下，`TaskSplitService` 会控制子任务的执行顺序
- Neo4j 连接配置在 `application.yml`，使用 Spring Data Neo4j
- **所有数据库操作必须使用业务 ID（taskId/userId），不能使用 Neo4j 的 @Id 字段**

### 前端开发

- 使用 Composition API 和 `<script setup>` 语法
- 统一使用 `src/api/` 中定义的 API 方法（`task.js`、`user.js`）
- 状态变更通过 Pinia store 管理（`src/store/modules/`）
- 路径别名使用：`@/components/...`、`@/api/...`、`@/store/...`
- Element Plus 图标需要单独导入：`@element-plus/icons-vue`
  - 示例：`import { Plus, Edit, Delete } from '@element-plus/icons-vue'`
- 开发时代理配置在 `vite.config.js`（`/api` → `http://localhost:8080`）
- 生产环境使用 Nginx 反向代理（`nginx.conf`）
- 可视化组件：
  - G6 组件适合交互式树形图（支持节点拖拽、缩放）
  - ECharts 组件适合静态数据展示

### 代码规范

**后端**：
- Service 层方法命名规范：
  - 查询：`get`、`find`、`query`
  - 创建：`create`、`add`
  - 更新：`update`、`modify`
  - 删除：`delete`、`remove`
- 异常处理：使用 `@RestControllerAdvice` 全局处理
- 日志记录：重要操作记录到 `TaskLog`
- 事务管理：使用 `@Transactional` 保证数据一致性

**前端**：
- 组件命名：PascalCase（如 `TaskList.vue`）
- 文件命名：
  - 组件：PascalCase
  - 工具文件：camelCase
  - 常量文件：UPPER_CASE
- API 调用：统一使用 async/await，避免回调地狱
- 错误处理：使用 try-catch 捕获异常，通过 Element Plus Message 显示

### 数据库操作

- Neo4j 默认连接：bolt://localhost:7687（本地）
- Docker 环境连接：bolt://neo4j:7687（容器内）
- 宿主机连接：bolt://localhost:17687（Docker 部署后）
- Neo4j Browser：
  - 本地：http://localhost:7474
  - Docker：http://localhost:17474
- 首次启动需运行 `init-neo4j.cypher` 创建测试用户
- Docker 部署时数据持久化在 Volume 中（`neo4j_data`、`neo4j_logs`、`neo4j_plugins`）
- Neo4j 认证：用户名 `neo4j`，密码 `neo4j123`

### Docker 资源限制

- **Neo4j**：最多 1 CPU、1GB 内存（预留 512MB）
- **后端**：最多 1 CPU、1GB 内存（预留 512MB）
- **前端**：最多 0.5 CPU、256MB 内存（预留 128MB）
- 如遇性能问题，可在 `docker-compose.yml` 中调整 `deploy.resources` 配置

## 测试用户

系统默认提供以下测试用户（通过 `init-neo4j.cypher` 创建），默认密码均为 `123456`：

**管理层**：
- 人类（Boss） - username: 人类
- 技术总监Agent（Manager）
- 质量与运维经理Agent（Manager）
- 需求经理Agent（Worker）

**开发工程师**（Worker）：
- java-dev, go-dev, python-dev, web-dev
- android-dev, ios-dev, harmonyos-dev

**测试与运维**（Worker）：
- qa-engineer, devops-engineer

## 常见问题与故障排查

### Neo4j 连接失败
- **症状**：后端启动时无法连接 Neo4j
- **排查**：
  1. 检查 Neo4j 是否启动：`docker ps | grep neo4j`
  2. 检查 Bolt 端口是否可访问：`telnet localhost 7687`（本地）或 `telnet localhost 17687`（Docker）
  3. 查看 Neo4j 日志：`docker-compose logs neo4j`
  4. 确认认证信息：用户名 `neo4j`，密码 `neo4j123`

### 后端健康检查失败
- **症状**：Docker 容器反复重启
- **排查**：
  1. 查看后端日志：`docker-compose logs backend`
  2. 检查 Neo4j 连接是否正常
  3. 等待 90 秒启动时间（Spring Boot 应用需要时间初始化）
  4. 手动测试健康检查：`curl http://localhost:8180/actuator/health`

### 前端无法访问后端 API
- **症状**：前端页面报错，API 请求失败
- **排查**：
  1. **开发环境**：确认后端运行在 `http://localhost:8080`
  2. **Docker 环境**：确认前端容器的 Nginx 配置正确代理 `/api`
  3. 检查浏览器控制台的网络请求，查看实际请求地址
  4. 确认 CORS 配置正确（后端应允许前端域名）

### 乐观锁冲突
- **症状**：更新任务时报错 `OptimisticLockingFailureException`
- **原因**：并发更新导致版本号不匹配
- **解决**：
  1. 重新查询任务获取最新版本号
  2. 使用最新数据进行更新操作
  3. 考虑添加重试机制

### Maven 编译失败
- **症状**：`mvn clean install` 失败
- **排查**：
  1. 确认 JDK 版本为 17：`java -version`
  2. 清理 Maven 缓存：`mvn clean`
  3. 跳过测试：`mvn install -DskipTests`
  4. 检查网络连接（Maven 需要下载依赖）

### 前端依赖安装失败
- **症状**：`npm install` 失败
- **排查**：
  1. 删除 `node_modules` 和 `package-lock.json`：`rm -rf node_modules package-lock.json`
  2. 清理 npm 缓存：`npm cache clean --force`
  3. 使用淘宝镜像：`npm config set registry https://registry.npmmirror.com`
  4. 重新安装：`npm install`
