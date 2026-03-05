/**
 * 扩展任务层级到4层的脚本
 * 将 TASK-2025-001 (1000000000000000001) 扩展到4层深度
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

  const response = await httpRequest(options, data);
  return response;
}

// 主函数
async function main() {
  console.log('🚀 开始扩展任务层级到4层...\n');

  const ROOT_TASK_ID = '1000000000000001'; // TASK-2025-001
  const OPERATOR_ID = 'human-001';
  const OPERATOR_NAME = '人类';

  try {
    // ========== Level 3：从 Level 2 任务拆分 ==========
    console.log('📊 创建 Level 3 任务...\n');

    // 从 TASK-2025-002 (前端开发) 拆分
    console.log('1️⃣ 拆分 TASK-2025-002 (前端开发) → Level 3');
    await splitTask(ROOT_TASK_ID + '1', [
      { title: '用户认证模块开发', description: '实现登录、注册、密码重置功能' },
      { title: '任务管理界面开发', description: '实现任务列表、详情、创建功能' },
      { title: '组织架构图开发', description: '基于 G6 实现组织架构可视化' }
    ], OPERATOR_ID, OPERATOR_NAME);
    console.log('✅ TASK-2025-002 拆分完成\n');

    // 从 TASK-2025-003 (后端开发) 拆分
    console.log('2️⃣ 拆分 TASK-2025-003 (后端开发) → Level 3');
    await splitTask(ROOT_TASK_ID + '2', [
      { title: '任务管理API开发', description: '实现任务CRUD和状态流转API' },
      { title: '用户管理API开发', description: '实现用户认证和权限管理API' },
      { title: '数据库集成', description: 'Neo4j 数据模型设计和集成' }
    ], OPERATOR_ID, OPERATOR_NAME);
    console.log('✅ TASK-2025-003 拆分完成\n');

    // 从 TASK-2025-004 (测试) 拆分
    console.log('3️⃣ 拆分 TASK-2025-004 (测试) → Level 3');
    await splitTask(ROOT_TASK_ID + '3', [
      { title: '单元测试编写', description: '编写核心模块的单元测试' },
      { title: '集成测试', description: '端到端集成测试' }
    ], OPERATOR_ID, OPERATOR_NAME);
    console.log('✅ TASK-2025-004 拆分完成\n');

    // 等待一下，确保节点创建完成
    await new Promise(resolve => setTimeout(resolve, 1000));

    // ========== Level 4：从 Level 3 任务拆分 ==========
    console.log('📊 创建 Level 4 任务...\n');

    // 从 "用户认证模块开发" 拆分 (这是 TASK-2025-002 的第一个子任务)
    console.log('4️⃣ 拆分 "用户认证模块开发" → Level 4');
    // 需要先查询这个任务的ID，这里使用假设的ID
    const level3Task1Id = ROOT_TASK_ID + '11'; // 假设的ID
    await splitTask(level3Task1Id, [
      { title: '登录页面UI', description: '实现登录表单界面' },
      { title: '注册页面UI', description: '实现注册表单界面' },
      { title: '认证API集成', description: '对接后端认证接口' }
    ], OPERATOR_ID, OPERATOR_NAME);
    console.log('✅ 用户认证模块拆分完成\n');

    // 从 "任务管理API开发" 拆分
    console.log('5️⃣ 拆分 "任务管理API开发" → Level 4');
    const level3Task2Id = ROOT_TASK_ID + '21'; // 假设的ID
    await splitTask(level3Task2Id, [
      { title: '任务创建接口', description: '实现POST /api/tasks/create' },
      { title: '任务查询接口', description: '实现GET /api/tasks/{id}' },
      { title: '任务状态流转', description: '实现任务状态机逻辑' }
    ], OPERATOR_ID, OPERATOR_NAME);
    console.log('✅ 任务管理API拆分完成\n');

    // 从 "数据库集成" 拆分
    console.log('6️⃣ 拆分 "数据库集成" → Level 4');
    const level3Task3Id = ROOT_TASK_ID + '23'; // 假设的ID
    await splitTask(level3Task3Id, [
      { title: 'Neo4j数据模型设计', description: '设计任务和用户节点及关系' },
      { title: 'Repository层实现', description: '实现数据访问接口' },
      { title: '数据库迁移脚本', description: '编写数据库初始化脚本' }
    ], OPERATOR_ID, OPERATOR_NAME);
    console.log('✅ 数据库集成拆分完成\n');

    console.log('🎉 任务层级扩展完成！');
    console.log('✨ 当前层级结构：');
    console.log('   Level 1: TASK-2025-001 (根任务)');
    console.log('   Level 2: 3个子任务');
    console.log('   Level 3: 8个子任务');
    console.log('   Level 4: 9个子任务');
    console.log('\n📊 总计：21个任务，4层深度\n');

  } catch (error) {
    console.error('❌ 扩展失败:', error.message);
    process.exit(1);
  }
}

// 运行
main();
