/**
 * 扩展任务层级到4层的脚本 v2
 * 使用正确的任务ID进行拆分
 */

const http = require('http');

const API_BASE = 'http://localhost:8180';

// HTTP 请求封装
function httpRequest(options, data = null) {
  return new Promise((resolve, reject) => {
    const req = http.request(options, (res) => {
      let body = '';
      res.on('data', (chunk) => body += chunk);
      res.on('end', () => {
        try {
          const response = JSON.parse(body);
          resolve(response);
        } catch (e) {
          resolve({ code: 500, message: 'Parse error', data: body });
        }
      });
    });

    req.on('error', reject);

    if (data) {
      req.write(JSON.stringify(data));
    }

    req.end();
  });
}

// 拆解任务
async function splitTask(parentTaskId, subTasks, operatorId, operatorName) {
  const options = {
    hostname: 'localhost',
    port: 8180,
    path: '/api/tasks/split',
    method: 'POST',
    headers: {
      'Content-Type': 'application/json'
    }
  };

  const data = {
    parentTaskId: parentTaskId,
    subTasks: subTasks.map(t => ({
      title: t.title,
      description: t.description,
      relationship: t.relationship || '子任务'
    })),
    executionMode: 'PARALLEL',
    operatorId: operatorId,
    operatorName: operatorName,
    splitMode: 'hierarchical'
  };

  console.log(`  调用API拆分任务 ${parentTaskId}，创建 ${subTasks.length} 个子任务...`);
  const response = await httpRequest(options, data);

  if (response.code !== 200) {
    console.error(`  ❌ 拆分失败:`, response.message);
    throw new Error(`拆分失败: ${response.message}`);
  }

  console.log(`  ✅ 成功创建 ${response.data.length} 个子任务`);
  return response.data;
}

// 主函数
async function main() {
  console.log('🚀 开始扩展任务层级到4层...\n');

  const ROOT_TASK_ID = '1000000000000000001'; // TASK-2025-001
  const TASK_002 = '1000000000000000002';     // TASK-2025-002 前端开发
  const TASK_003 = '1000000000000000003';     // TASK-2025-003 后端开发
  const TASK_004 = '1000000000000000004';     // TASK-2025-004 测试
  const OPERATOR_ID = 'human-001';
  const OPERATOR_NAME = '人类';

  try {
    // ========== Level 3：从 Level 2 任务拆分 ==========

    console.log('📊 Level 3：从 Level 2 任务拆分\n');

    // 1. 从 TASK-2025-002 (前端开发) 拆分
    console.log('1️⃣ 拆分 TASK-2025-002 (前端开发) → Level 3');
    const level3_tasks_002 = await splitTask(TASK_002, [
      { title: '用户认证模块开发', description: '实现登录、注册、密码重置功能', relationship: '前端子任务1' },
      { title: '任务管理界面开发', description: '实现任务列表、详情、创建功能', relationship: '前端子任务2' },
      { title: '组织架构图开发', description: '基于 G6 实现组织架构可视化', relationship: '前端子任务3' }
    ], OPERATOR_ID, OPERATOR_NAME);

    const TASK_002_1 = level3_tasks_002[0].taskId;  // 用户认证模块开发
    const TASK_002_2 = level3_tasks_002[1].taskId;  // 任务管理界面开发
    const TASK_002_3 = level3_tasks_002[2].taskId;  // 组织架构图开发
    console.log(`   创建的任务ID: ${TASK_002_1}, ${TASK_002_2}, ${TASK_002_3}\n`);

    // 2. 从 TASK-2025-003 (后端开发) 拆分
    console.log('2️⃣ 拆分 TASK-2025-003 (后端开发) → Level 3');
    const level3_tasks_003 = await splitTask(TASK_003, [
      { title: '任务管理API开发', description: '实现任务CRUD和状态流转API', relationship: '后端子任务1' },
      { title: '用户管理API开发', description: '实现用户认证和权限管理API', relationship: '后端子任务2' },
      { title: '数据库集成', description: 'Neo4j 数据模型设计和集成', relationship: '后端子任务3' }
    ], OPERATOR_ID, OPERATOR_NAME);

    const TASK_003_1 = level3_tasks_003[0].taskId;  // 任务管理API开发
    const TASK_003_2 = level3_tasks_003[1].taskId;  // 用户管理API开发
    const TASK_003_3 = level3_tasks_003[2].taskId;  // 数据库集成
    console.log(`   创建的任务ID: ${TASK_003_1}, ${TASK_003_2}, ${TASK_003_3}\n`);

    // 3. 从 TASK-2025-004 (测试) 拆分
    console.log('3️⃣ 拆分 TASK-2025-004 (测试) → Level 3');
    const level3_tasks_004 = await splitTask(TASK_004, [
      { title: '单元测试编写', description: '编写核心模块的单元测试', relationship: '测试子任务1' },
      { title: '集成测试', description: '端到端集成测试', relationship: '测试子任务2' }
    ], OPERATOR_ID, OPERATOR_NAME);

    const TASK_004_1 = level3_tasks_004[0].taskId;  // 单元测试编写
    const TASK_004_2 = level3_tasks_004[1].taskId;  // 集成测试
    console.log(`   创建的任务ID: ${TASK_004_1}, ${TASK_004_2}\n`);

    // 等待一下，确保数据保存
    await new Promise(resolve => setTimeout(resolve, 500));

    // ========== Level 4：从 Level 3 任务拆分 ==========

    console.log('📊 Level 4：从 Level 3 任务拆分\n');

    // 4. 从 "用户认证模块开发" 拆分
    console.log('4️⃣ 拆分 "用户认证模块开发" → Level 4');
    await splitTask(TASK_002_1, [
      { title: '登录页面UI', description: '实现登录表单界面', relationship: 'UI子任务1' },
      { title: '注册页面UI', description: '实现注册表单界面', relationship: 'UI子任务2' },
      { title: '认证API集成', description: '对接后端认证接口', relationship: 'API集成任务' }
    ], OPERATOR_ID, OPERATOR_NAME);
    console.log('');

    // 5. 从 "任务管理API开发" 拆分
    console.log('5️⃣ 拆分 "任务管理API开发" → Level 4');
    await splitTask(TASK_003_1, [
      { title: '任务创建接口', description: '实现POST /api/tasks/create', relationship: '接口子任务1' },
      { title: '任务查询接口', description: '实现GET /api/tasks/{id}', relationship: '接口子任务2' },
      { title: '任务状态流转', description: '实现任务状态机逻辑', relationship: '状态流转子任务' }
    ], OPERATOR_ID, OPERATOR_NAME);
    console.log('');

    // 6. 从 "数据库集成" 拆分
    console.log('6️⃣ 拆分 "数据库集成" → Level 4');
    await splitTask(TASK_003_3, [
      { title: 'Neo4j数据模型设计', description: '设计任务和用户节点及关系', relationship: '模型设计任务' },
      { title: 'Repository层实现', description: '实现数据访问接口', relationship: 'Repository任务' },
      { title: '数据库迁移脚本', description: '编写数据库初始化脚本', relationship: '迁移脚本任务' }
    ], OPERATOR_ID, OPERATOR_NAME);
    console.log('');

    console.log('🎉 任务层级扩展完成！');
    console.log('\n✨ 层级结构：');
    console.log('   Level 1: TASK-2025-001 (根任务)');
    console.log('   Level 2: 3个子任务 (前端、后端、测试)');
    console.log('   Level 3: 8个子任务');
    console.log('     - 前端: 3个子任务');
    console.log('     - 后端: 3个子任务');
    console.log('     - 测试: 2个子任务');
    console.log('   Level 4: 9个子任务');
    console.log('     - 用户认证模块: 3个子任务');
    console.log('     - 任务管理API: 3个子任务');
    console.log('     - 数据库集成: 3个子任务');
    console.log('\n📊 总计：21个任务，4层深度\n');

  } catch (error) {
    console.error('❌ 扩展失败:', error.message);
    process.exit(1);
  }
}

// 运行
main();
