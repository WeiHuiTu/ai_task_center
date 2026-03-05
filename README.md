# AI研发团队

一个可拆解、可流转、可追溯的多人协作任务管理平台，支持AI驱动的研发团队协作模式。

## 功能特性

- ✅ 任务可拆解成树形结构（最多3层）
- ✅ 支持并行/串行执行模式
- ✅ 子任务进度自动聚合到父任务
- ✅ 支持任务中途交接
- ✅ 完整的状态流转控制和操作日志
- ✅ 三种角色：Boss（老板）、Manager（经理）、Worker（工程师）

## 技术栈

### 后端
- Spring Boot 3.2.0
- Java 17
- Neo4j 5.15
- Maven

### 前端
- Vue 3
- Vite
- Element Plus
- Pinia
- Axios

## 项目结构

```
taskcenter/
├── taskcenter-backend/          # 后端项目
│   ├── taskcenter-api/          # API接口层
│   ├── taskcenter-service/      # 业务逻辑层
│   ├── taskcenter-domain/       # 领域模型层
│   ├── taskcenter-infrastructure/ # 基础设施层
│   └── taskcenter-common/       # 公共组件
│
└── taskcenter-frontend/         # 前端项目
    └── src/
        ├── api/                 # API调用
        ├── views/               # 页面视图
        ├── components/          # 公共组件
        ├── store/               # 状态管理
        └── router/              # 路由配置
```

## 快速开始

### 方式一：Docker 部署（推荐）

#### 完整部署

```bash
# 构建并启动所有服务（Neo4j + 后端 + 前端）
docker-compose up -d

# 查看日志
docker-compose logs -f

# 访问应用
# 前端: http://localhost
# 后端 API: http://localhost:8080
```

#### 开发模式（仅 Neo4j）

```bash
# 只启动 Neo4j
docker-compose -f docker-compose.dev.yml up -d

# 然后分别在本地启动后端和前端（见下方）
```

详细 Docker 部署指南请查看 [DOCKER.md](./DOCKER.md)

### 方式二：本地部署

#### 前置条件

1. 安装 JDK 17
2. 安装 Maven 3.6+
3. 安装 Neo4j 5.15
4. 安装 Node.js 18+
5. 安装 npm 或 yarn

#### 1. 启动 Neo4j

```bash
# Docker
docker run -p 7474:7474 -p 7687:7687 \
  -e NEO4J_AUTH=neo4j/neo4j123 \
  neo4j:5.15-community
```

#### 2. 启动后端

```bash
cd taskcenter-backend

# 编译项目
mvn clean install

# 运行应用
cd taskcenter-api
mvn spring-boot:run
```

后端服务将在 http://localhost:8080 启动

#### 3. 启动前端

```bash
cd taskcenter-frontend

# 安装依赖
npm install

# 启动开发服务器
npm run dev
```

前端应用将在 http://localhost:3000 启动

## 初始化数据

首次启动后，需要创建测试用户。通过 Docker 部署时，会自动执行 `init-neo4j.cypher` 初始化脚本创建以下用户：

- 人类（Boss）
- 技术总监Agent（Manager）
- 质量与运维经理Agent（Manager）
- 需求经理Agent（Worker）
- 各类开发工程师Agent（Worker）

默认密码均为：`123456`

## 使用流程

### 1. Boss创建任务
- 登录后切换到Boss角色
- 点击"创建任务"
- 填写任务信息并提交

### 2. Manager拆解任务
- 切换到Manager角色
- 在任务列表中找到任务
- 点击"拆解"按钮
- 设置执行模式（并行/串行）
- 添加子任务并提交

### 3. Manager分配任务
- 切换到Manager角色
- 在任务列表中找到待分配的任务
- 点击"分配"按钮
- 选择工程师并提交

### 4. Worker上报进度
- 切换到Worker角色
- 在任务列表中找到分配给自己的任务
- 点击"上报"按钮
- 填写进度和工作描述并提交

### 5. 进度自动聚合
- 子任务进度更新后，父任务进度自动计算
- 所有子任务完成后，父任务自动完成

## API 文档

### 任务相关

- `POST /api/tasks/create` - 创建任务
- `POST /api/tasks/split` - 拆解任务
- `POST /api/tasks/assign` - 分配任务给工程师
- `POST /api/tasks/progress` - 上报进度
- `POST /api/tasks/transfer` - 转移任务给其他工程师
- `GET /api/tasks/{id}` - 查询任务详情
- `GET /api/tasks/{id}/tree` - 查询任务树
- `GET /api/tasks/root` - 查询根任务列表
- `GET /api/tasks/by-role/{userId}` - 根据角色查询任务

### 用户相关

- `POST /api/users/create` - 创建用户
- `GET /api/users/all` - 查询所有用户
- `GET /api/users/by-role/{role}` - 根据角色查询用户
- `POST /api/users/switch-role` - 切换角色

## 数据模型

### Task（任务）
- taskCode: 任务编号
- title: 任务标题
- description: 任务描述
- parentId: 父任务ID
- level: 层级（1-3）
- path: 树路径
- status: 任务状态
- progressPercentage: 进度百分比
- executionMode: 执行模式（并行/串行）

### User（用户）
- userId: 用户ID
- username: 用户名
- role: 角色（Boss/Manager/Worker）
- capabilities: 技能列表

## 开发说明

### 后端开发
- 遵循DDD分层架构
- 使用Spring Data Neo4j进行数据访问
- 实现图数据库的节点和关系管理

### 前端开发
- 使用Vue 3 Composition API
- 使用Pinia进行状态管理
- 使用Element Plus组件库

## 许可证

MIT License
