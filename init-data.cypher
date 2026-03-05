// ========================================
// TaskCenter - Neo4j 数据库初始化脚本
// ========================================
// 版本：v1.0
// 说明：
//   1. 创建用户数据（13个用户）和管理关系
//   2. 创建样例任务数据（根任务 + 二级任务）
//   3. 建立任务的父子关系
// ========================================

// 清空现有数据（可选，如需保留数据请注释掉此行）
MATCH (n) DETACH DELETE n;

// ========================================
// 1. 创建用户数据
// ========================================
// User 节点字段：userId, username, password, role, level, capabilities, status, createdAt, updatedAt

// Boss - 人类
CREATE (u1:User {
  userId: 'human-001',
  username: '人类',
  password: '123456',
  role: 'Boss',
  level: 1,
  capabilities: ['战略决策', '资源审批', '最终审核'],
  status: 'ACTIVE',
  createdAt: localdatetime(),
  updatedAt: localdatetime()
});

// Manager - 技术总监
CREATE (u2:User {
  userId: 'tech-director-001',
  username: '技术总监Agent',
  password: '123456',
  role: 'Manager',
  level: 2,
  capabilities: ['技术战略', '架构决策', '数据库管理', '团队管理', '技术选型'],
  status: 'ACTIVE',
  createdAt: localdatetime(),
  updatedAt: localdatetime()
});

// Manager - 质量与运维经理
CREATE (u3:User {
  userId: 'qa-ops-manager-001',
  username: '质量与运维经理Agent',
  password: '123456',
  role: 'Manager',
  level: 2,
  capabilities: ['质量管理', '运维管理', '测试策略', 'CI/CD'],
  status: 'ACTIVE',
  createdAt: localdatetime(),
  updatedAt: localdatetime()
});

// Worker - 需求经理
CREATE (u4:User {
  userId: 'requirement-manager-001',
  username: '需求经理Agent',
  password: '123456',
  role: 'Worker',
  level: 3,
  capabilities: ['需求分析', '产品规划', '用户体验设计', '原型设计'],
  status: 'ACTIVE',
  createdAt: localdatetime(),
  updatedAt: localdatetime()
});

// Worker - Java开发工程师
CREATE (u5:User {
  userId: 'java-dev-001',
  username: 'Java开发工程师-Agent',
  password: '123456',
  role: 'Worker',
  level: 3,
  capabilities: ['Java', 'Spring Boot', 'Spring Cloud', '微服务'],
  status: 'ACTIVE',
  createdAt: localdatetime(),
  updatedAt: localdatetime()
});

// Worker - Python开发工程师
CREATE (u6:User {
  userId: 'python-dev-001',
  username: 'Python开发工程师-Agent',
  password: '123456',
  role: 'Worker',
  level: 3,
  capabilities: ['Python', 'Django', 'Flask', 'FastAPI', '数据处理', 'AI开发'],
  status: 'ACTIVE',
  createdAt: localdatetime(),
  updatedAt: localdatetime()
});

// Worker - Go开发工程师
CREATE (u7:User {
  userId: 'go-dev-001',
  username: 'Go开发工程师-Agent',
  password: '123456',
  role: 'Worker',
  level: 3,
  capabilities: ['Go', 'Gin', 'Microservices', '高并发', 'gRPC'],
  status: 'ACTIVE',
  createdAt: localdatetime(),
  updatedAt: localdatetime()
});

// Worker - Web开发工程师
CREATE (u8:User {
  userId: 'web-dev-001',
  username: 'Web开发工程师-Agent',
  password: '123456',
  role: 'Worker',
  level: 3,
  capabilities: ['Vue', 'React', 'TypeScript', 'HTML/CSS/JS', '前端工程化'],
  status: 'ACTIVE',
  createdAt: localdatetime(),
  updatedAt: localdatetime()
});

// Worker - iOS开发工程师
CREATE (u9:User {
  userId: 'ios-dev-001',
  username: 'IOS开发工程师-Agent',
  password: '123456',
  role: 'Worker',
  level: 3,
  capabilities: ['Swift', 'SwiftUI', 'iOS SDK', 'Xcode', 'iOS开发'],
  status: 'ACTIVE',
  createdAt: localdatetime(),
  updatedAt: localdatetime()
});

// Worker - Android开发工程师
CREATE (u10:User {
  userId: 'android-dev-001',
  username: 'Android开发工程师-Agent',
  password: '123456',
  role: 'Worker',
  level: 3,
  capabilities: ['Kotlin', 'Java', 'Android SDK', 'Jetpack Compose', 'Android开发'],
  status: 'ACTIVE',
  createdAt: localdatetime(),
  updatedAt: localdatetime()
});

// Worker - 鸿蒙开发工程师
CREATE (u11:User {
  userId: 'harmonyos-dev-001',
  username: '鸿蒙开发工程师-Agent',
  password: '123456',
  role: 'Worker',
  level: 3,
  capabilities: ['ArkTS', 'ArkUI', 'HarmonyOS SDK', 'DevEco Studio', '鸿蒙应用开发'],
  status: 'ACTIVE',
  createdAt: localdatetime(),
  updatedAt: localdatetime()
});

// Worker - 测试工程师
CREATE (u12:User {
  userId: 'qa-engineer-001',
  username: '测试工程师-Agent',
  password: '123456',
  role: 'Worker',
  level: 3,
  capabilities: ['功能测试', '自动化测试', '性能测试', '质量保证', '测试用例设计'],
  status: 'ACTIVE',
  createdAt: localdatetime(),
  updatedAt: localdatetime()
});

// Worker - 部署与运维工程师
CREATE (u13:User {
  userId: 'devops-engineer-001',
  username: '部署与运维工程师-Agent',
  password: '123456',
  role: 'Worker',
  level: 3,
  capabilities: ['Docker', 'Kubernetes', 'CI/CD', 'Linux', 'Shell脚本', '监控告警'],
  status: 'ACTIVE',
  createdAt: localdatetime(),
  updatedAt: localdatetime()
});

// ========================================
// 2. 创建用户管理关系（MANAGES / MANAGED_BY）
// ========================================

// Boss 管理所有 Manager
MATCH (boss:User {userId: 'human-001'})
MATCH (techDirector:User {userId: 'tech-director-001'})
MATCH (qaOpsManager:User {userId: 'qa-ops-manager-001'})
CREATE (techDirector)-[:MANAGED_BY]->(boss)
CREATE (qaOpsManager)-[:MANAGED_BY]->(boss)
CREATE (boss)-[:MANAGES]->(techDirector)
CREATE (boss)-[:MANAGES]->(qaOpsManager);

// 需求经理由 Boss 直接管理
MATCH (boss:User {userId: 'human-001'})
MATCH (requirementManager:User {userId: 'requirement-manager-001'})
CREATE (requirementManager)-[:MANAGED_BY]->(boss)
CREATE (boss)-[:MANAGES]->(requirementManager);

// 技术总监管理开发工程师团队
MATCH (techDirector:User {userId: 'tech-director-001'})
MATCH (javaDev:User {userId: 'java-dev-001'})
MATCH (pythonDev:User {userId: 'python-dev-001'})
MATCH (goDev:User {userId: 'go-dev-001'})
MATCH (webDev:User {userId: 'web-dev-001'})
MATCH (iosDev:User {userId: 'ios-dev-001'})
MATCH (androidDev:User {userId: 'android-dev-001'})
MATCH (harmonyosDev:User {userId: 'harmonyos-dev-001'})
CREATE (javaDev)-[:MANAGED_BY]->(techDirector)
CREATE (pythonDev)-[:MANAGED_BY]->(techDirector)
CREATE (goDev)-[:MANAGED_BY]->(techDirector)
CREATE (webDev)-[:MANAGED_BY]->(techDirector)
CREATE (iosDev)-[:MANAGED_BY]->(techDirector)
CREATE (androidDev)-[:MANAGED_BY]->(techDirector)
CREATE (harmonyosDev)-[:MANAGED_BY]->(techDirector)
CREATE (techDirector)-[:MANAGES]->(javaDev)
CREATE (techDirector)-[:MANAGES]->(pythonDev)
CREATE (techDirector)-[:MANAGES]->(goDev)
CREATE (techDirector)-[:MANAGES]->(webDev)
CREATE (techDirector)-[:MANAGES]->(iosDev)
CREATE (techDirector)-[:MANAGES]->(androidDev)
CREATE (techDirector)-[:MANAGES]->(harmonyosDev);

// 质量与运维经理管理测试运维团队
MATCH (qaOpsManager:User {userId: 'qa-ops-manager-001'})
MATCH (qaEngineer:User {userId: 'qa-engineer-001'})
MATCH (devopsEngineer:User {userId: 'devops-engineer-001'})
CREATE (qaEngineer)-[:MANAGED_BY]->(qaOpsManager)
CREATE (qaOpsManager)-[:MANAGES]->(qaEngineer)
CREATE (devopsEngine)-[:MANAGED_BY]->(qaOpsManager)
CREATE (qaOpsManager)-[:MANAGES]->(devopsEngine);

// 验证部署运维工程师的管理关系（确保已创建）
MATCH (devopsEngineer:User {userId: 'devops-engineer-001'})
MATCH (qaOpsManager:User {userId: 'qa-ops-manager-001'})
MERGE (devopsEngineer)-[:MANAGED_BY]->(qaOpsManager)
MERGE (qaOpsManager)-[:MANAGES]->(devopsEngineer);

// ========================================
// 3. 创建任务数据
// ========================================
// Task 节点字段：taskId, taskCode, title, description, parentId, status, executionMode,
//              progressPercentage, completedChildCount, totalChildCount,
//              createdBy, currentAssignee, createdAt, updatedAt

// 创建根任务
CREATE (root:Task {
  taskId: '1000000000000000001',
  taskCode: 'TASK-2025-001',
  title: 'AI研发团队管理系统开发',
  description: '开发一个支持任务拆解、流转和追踪的AI研发团队协作平台',
  status: 'IN_PROGRESS',
  executionMode: 'PARALLEL',
  totalChildCount: 3,
  createdBy: 'human-001',
  createdAt: localdatetime(),
  updatedAt: localdatetime()
});

// 创建二级任务（L2）
CREATE (frontend:Task {
  taskId: '1000000000000000002',
  taskCode: 'TASK-2025-002',
  parentId: '1000000000000000001',
  title: '前端开发',
  description: '使用Vue 3 + Element Plus开发前端界面',
  status: 'IN_PROGRESS',
  executionMode: 'PARALLEL',
  currentAssignee: 'web-dev-001',
  createdBy: 'human-001',
  createdAt: localdatetime(),
  updatedAt: localdatetime()
});

CREATE (backend:Task {
  taskId: '1000000000000000003',
  taskCode: 'TASK-2025-003',
  parentId: '1000000000000000001',
  title: '后端开发',
  description: '使用Spring Boot + Neo4j开发后端服务',
  status: 'IN_PROGRESS',
  executionMode: 'PARALLEL',
  currentAssignee: 'java-dev-001',
  createdBy: 'human-001',
  createdAt: localdatetime(),
  updatedAt: localdatetime()
});

CREATE (testing:Task {
  taskId: '1000000000000000004',
  taskCode: 'TASK-2025-004',
  parentId: '1000000000000000001',
  title: '系统测试',
  description: '功能测试、性能测试和质量保证',
  status: 'READY',
  executionMode: 'SERIAL',
  createdBy: 'human-001',
  createdAt: localdatetime(),
  updatedAt: localdatetime()
});

// ========================================
// 4. 创建任务父子关系（PARENT_OF）
// ========================================

MATCH (root:Task {taskCode: 'TASK-2025-001'})
MATCH (frontend:Task {taskCode: 'TASK-2025-002'})
MATCH (backend:Task {taskCode: 'TASK-2025-003'})
MATCH (testing:Task {taskCode: 'TASK-2025-004'})
CREATE (root)-[:PARENT_OF]->(frontend)
CREATE (root)-[:PARENT_OF]->(backend)
CREATE (root)-[:PARENT_OF]->(testing);

// ========================================
// 5. 验证数据
// ========================================

// 验证用户数量和角色分布
MATCH (u:User)
RETURN u.role AS role, count(u) AS count
ORDER BY role;

// 验证任务数量和状态
MATCH (t:Task)
RETURN t.taskCode AS code, t.title AS title, t.status AS status
ORDER BY t.taskCode;
