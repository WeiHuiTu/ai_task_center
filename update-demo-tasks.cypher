// 更新样板任务数据 - 展示不同状态和进度

// 1. 根节点：进行中，45%
MATCH (t:Task {taskId: '1000000000000000001'})
SET t.status = 'IN_PROGRESS',
    t.progressPercentage = 45,
    t.currentAssignee = '技术总监',
    t.completedChildCount = 1,
    t.totalChildCount = 3;

// 2. 第一层任务

// 2.1 前端开发 - 已完成，100%，有执行人
MATCH (t:Task {taskId: '1000000000000000002'})
SET t.status = 'COMPLETED',
    t.progressPercentage = 100,
    t.currentAssignee = 'web-dev',
    t.completedChildCount = 3,
    t.totalChildCount = 3;

// 2.2 后端开发 - 进行中，60%，有执行人
MATCH (t:Task {taskId: '1000000000000000003'})
SET t.status = 'IN_PROGRESS',
    t.progressPercentage = 60,
    t.currentAssignee = 'java-dev',
    t.completedChildCount = 1,
    t.totalChildCount = 3;

// 2.3 系统测试 - 准备就绪，0%，无执行人
MATCH (t:Task {taskId: '1000000000000000004'})
SET t.status = 'READY',
    t.progressPercentage = 0,
    t.currentAssignee = null;

// 3. 第二层任务（前端子任务 - 都已完成）

// 3.1 前端框架搭建 - 已完成
MATCH (t:Task {taskId: '287487106450722816'})
SET t.status = 'COMPLETED',
    t.progressPercentage = 100,
    t.currentAssignee = 'web-dev',
    t.completedChildCount = 3,
    t.totalChildCount = 3;

// 3.2 页面组件开发 - 已完成
MATCH (t:Task {taskId: '287487106454917120'})
SET t.status = 'COMPLETED',
    t.progressPercentage = 100,
    t.currentAssignee = 'web-dev';

// 3.3 图表可视化 - 已完成
MATCH (t:Task {taskId: '287487106454917121'})
SET t.status = 'COMPLETED',
    t.progressPercentage = 100,
    t.currentAssignee = 'web-dev';

// 4. 第二层任务（后端子任务 - 混合状态）

// 4.1 API开发 - 进行中，80%
MATCH (t:Task {taskId: '287487118475792384'})
SET t.status = 'IN_PROGRESS',
    t.progressPercentage = 80,
    t.currentAssignee = 'java-dev',
    t.completedChildCount = 2,
    t.totalChildCount = 3;

// 4.2 图数据库集成 - 已完成，100%
MATCH (t:Task {taskId: '287487118475792385'})
SET t.status = 'COMPLETED',
    t.progressPercentage = 100,
    t.currentAssignee = 'python-dev';

// 4.3 数据库优化 - 进行中，40%
MATCH (t:Task {taskId: '287487118475792386'})
SET t.status = 'IN_PROGRESS',
    t.progressPercentage = 40,
    t.currentAssignee = 'dba',
    t.completedChildCount = 1,
    t.totalChildCount = 3;

// 5. 第二层任务（测试子任务 - 待分配状态）

// 5.1 单元测试编写 - 待分配
MATCH (t:Task {taskId: '287487119016857600'})
SET t.status = 'PENDING',
    t.progressPercentage = 0,
    t.currentAssignee = null;

// 5.2 集成测试 - 待分配
MATCH (t:Task {taskId: '287487119016857601'})
SET t.status = 'PENDING',
    t.progressPercentage = 0,
    t.currentAssignee = null;

// 6. 第三层任务（前端框架的子任务 - 都已完成）

// 6.1 任务列表UI - 已完成
MATCH (t:Task {taskId: '287487122254860288'})
SET t.status = 'COMPLETED',
    t.progressPercentage = 100,
    t.currentAssignee = 'web-dev';

// 6.2 任务详情UI - 已完成
MATCH (t:Task {taskId: '287487122254860289'})
SET t.status = 'COMPLETED',
    t.progressPercentage = 100,
    t.currentAssignee = 'ui-designer';

// 6.3 API接口对接 - 已完成
MATCH (t:Task {taskId: '287487122254860290'})
SET t.status = 'COMPLETED',
    t.progressPercentage = 100,
    t.currentAssignee = 'web-dev';

// 7. 第三层任务（API开发的子任务 - 混合状态）

// 7.1 创建任务API - 已完成
MATCH (t:Task {taskId: '287487123194384384'})
SET t.status = 'COMPLETED',
    t.progressPercentage = 100,
    t.currentAssignee = 'java-dev';

// 7.2 查询任务API - 进行中，90%
MATCH (t:Task {taskId: '287487123194384385'})
SET t.status = 'IN_PROGRESS',
    t.progressPercentage = 90,
    t.currentAssignee = 'java-dev';

// 7.3 更新任务API - 进行中，50%
MATCH (t:Task {taskId: '287487123194384386'})
SET t.status = 'IN_PROGRESS',
    t.progressPercentage = 50,
    t.currentAssignee = 'java-dev';

// 8. 第三层任务（数据库优化的子任务 - 混合状态）

// 8.1 Neo4j索引优化 - 已完成
MATCH (t:Task {taskId: '287487123601231872'})
SET t.status = 'COMPLETED',
    t.progressPercentage = 100,
    t.currentAssignee = 'dba';

// 8.2 Repository层优化 - 进行中，60%
MATCH (t:Task {taskId: '287487123601231873'})
SET t.status = 'IN_PROGRESS',
    t.progressPercentage = 60,
    t.currentAssignee = 'java-dev';

// 8.3 查询性能调优 - 待分配
MATCH (t:Task {taskId: '287487123601231874'})
SET t.status = 'PENDING',
    t.progressPercentage = 0,
    t.currentAssignee = null;

// 显示更新后的统计
MATCH (t:Task)
WHERE t.taskId STARTS WITH '1000000000000000001' OR t.taskId STARTS WITH '2874'
RETURN t.status as status, count(*) as count, avg(t.progressPercentage) as avgProgress
ORDER BY t.status;
