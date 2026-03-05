<template>
  <div class="organization-chart-g6">
    <div ref="chartRef" class="chart-container"></div>
  </div>
</template>

<script setup>
import { ref, onMounted, onUnmounted, watch, nextTick } from 'vue'
import { Graph } from '@antv/g6'

const props = defineProps({
  chartData: {
    type: Object,
    required: true,
    default: () => ({
      nodes: [],
      links: []
    })
  }
})

const chartRef = ref(null)
const isGraphReady = ref(false)
let graph = null

/**
 * 根据角色获取节点大小
 */
const getSymbolSize = (role) => {
  const sizeMap = {
    'Boss': 70,
    'Manager': 55,
    'Worker': 40
  }
  return sizeMap[role] || 40
}

/**
 * 根据角色获取节点颜色
 */
const getNodeColor = (role) => {
  const colorMap = {
    'Boss': '#ff4757',      // 鲜红色
    'Manager': '#ffa502',    // 橙色
    'Worker': '#2ed573'      // 绿色
  }
  return colorMap[role] || '#409eff'
}

/**
 * 根据角色获取边框颜色
 */
const getStrokeColor = (role) => {
  const strokeMap = {
    'Boss': '#ffffff',      // 白色边框
    'Manager': '#ffffff',   // 白色边框
    'Worker': '#ffffff'     // 白色边框
  }
  return strokeMap[role] || '#ffffff'
}

/**
 * 根据角色获取边框宽度
 */
const getStrokeWidth = (role) => {
  const widthMap = {
    'Boss': 4,
    'Manager': 3,
    'Worker': 2
  }
  return widthMap[role] || 2
}

/**
 * 根据角色获取图标
 */
const getRoleIcon = (role) => {
  const iconMap = {
    'Boss': '👑',
    'Manager': '🎯',
    'Worker': '⚙️'
  }
  return iconMap[role] || '👤'
}

/**
 * 根据角色获取角色标签
 */
const getRoleLabel = (role) => {
  const labelMap = {
    'Boss': '老板',
    'Manager': '经理',
    'Worker': '工程师'
  }
  return labelMap[role] || role
}

/**
 * 创建标题和图例
 */
const createUIElements = (container) => {
  // 创建图例容器
  const legendContainer = document.createElement('div')
  legendContainer.className = 'g6-legend'
  legendContainer.innerHTML = `
    <div class="legend-title">📋 角色图例</div>
    <div class="legend-item">
      <span class="legend-icon boss"></span>
      <span class="legend-text">👑 Boss（老板）</span>
    </div>
    <div class="legend-item">
      <span class="legend-icon manager"></span>
      <span class="legend-text">🎯 Manager（经理）</span>
    </div>
    <div class="legend-item">
      <span class="legend-icon worker"></span>
      <span class="legend-text">⚙️ Worker（工程师）</span>
    </div>
  `
  container.appendChild(legendContainer)

  // 创建标题
  const titleContainer = document.createElement('div')
  titleContainer.className = 'g6-title'
  titleContainer.textContent = 'AI研发团队组织架构'
  container.appendChild(titleContainer)

  // 创建 Tooltip 容器
  const tooltipContainer = document.createElement('div')
  tooltipContainer.id = 'g6-org-tooltip'
  tooltipContainer.className = 'g6-tooltip'
  tooltipContainer.style.display = 'none'
  container.appendChild(tooltipContainer)
}

/**
 * 初始化图表
 */
const initGraph = async () => {
  await nextTick()
  if (!chartRef.value) return

  const width = chartRef.value.scrollWidth || 800
  const height = 650

  const container = chartRef.value

  // 清空容器
  container.innerHTML = ''

  // 创建 UI 元素
  createUIElements(container)

  try {
    graph = new Graph({
      container: container,
      width,
      height,
      autoFit: 'view',
      autoResize: true,
      padding: 50,
      node: {
        style: {
          // 标签配置
          label: true,  // 启用标签
          labelText: (d) => {
            // 尝试从不同位置获取数据
            const data = d.data || d
            const role = data.role || 'Worker'
            const name = data.name || d.id || 'Unknown'
            const icon = getRoleIcon(role)
            return `${icon} ${name}`
          },
          // 标签位置
          labelPlacement: 'bottom',
          labelOffset: 8,  // 标签与节点的距离
          // 根据角色设置不同颜色
          fill: (d) => {
            const role = d.data.role
            if (role === 'Boss') return '#ff4757'      // 鲜红色
            if (role === 'Manager') return '#ffa502'   // 橙色
            return '#2ed573'                           // 绿色
          },
          // 根据层级设置节点大小
          size: (d) => {
            const level = d.data.level
            if (level === 1) return 70     // Boss - 最大
            if (level === 2) return 55     // Manager - 中等
            return 40                         // Worker - 较小
          },
          stroke: '#fff',
          lineWidth: (d) => {
            const level = d.data.level
            if (level === 1) return 4
            if (level === 2) return 3
            return 2
          },
          labelFill: '#333',
          labelFontSize: (d) => d.data.level === 1 ? 14 : 12,
          labelFontWeight: (d) => d.data.level === 1 ? 'bold' : 'normal',
          labelMaxWidth: 180,
          labelWordWrap: true,
          labelBackground: true,
          labelBackgroundFill: (d) => {
            const role = d.data.role
            if (role === 'Boss') return 'rgba(255, 71, 87, 0.15)'
            return 'rgba(255, 255, 255, 0.9)'
          },
          labelBackgroundRadius: 6,
          labelPadding: 6,
          shadowColor: 'rgba(0, 0, 0, 0.15)',
          shadowBlur: 8,
          ports: []
        },
        // 使用 role 作为分组字段，不同角色不同颜色
        palette: {
          type: 'group',
          field: 'role'
        }
      },
      edge: {
        style: {
          stroke: '#91d5ff',
          lineWidth: 2,
          endArrow: true
        }
      },
      layout: {
        type: 'd3-force',

        // 启用聚类
        clustering: true,
        nodeClusterBy: 'role',        // 按 role 字段聚类

        // 根据层级设置不同的边距
        link: {
          distance: (d) => {
            const sourceLevel = d.source.data.level;
            const targetLevel = d.target.data.level;

            if (sourceLevel === 1) return 300;      // Boss 到经理
            if (sourceLevel === 2) return 220;      // 经理到员工
            return 180;                              // 其他
          },
        },

        // 层级越高的节点斥力越强（更分散）
        manyBody: {
          strength: (d) => {
            const level = d.data.level;
            if (level === 1) return -400;    // Boss 强斥力
            if (level === 2) return -250;    // 经理中强斥力
            return -300;                      // 员工强斥力（从 -150 增加到 -300）
          },
        },

        // 添加中心力保持整体在画布中心
        center: {
          strength: 0.15,
        },

        // 防止节点重叠
        collide: {
          radius: (d) => {
            const level = d.data.level;
            return level === 1 ? 50 : level === 2 ? 35 : 25;
          },
          iterations: 2,
        },

        // 可选：将同角色的节点拉向同一区域
        radial: {
          strength: 0.05,
          radius: (d) => {
            if (d.data.role === 'Boss') return 0;
            if (d.data.role === 'Manager') return 250;
            return 450;
          },
        },

        // 布局收敛参数
        alphaMin: 0.001,
        alphaDecay: 0.025,
        velocityDecay: 0.4,
      },
      behaviors: [
        'zoom-canvas',             // 缩放画布
        'drag-canvas',             // 拖动画布
        'drag-element-force'       // 拖动节点（force 布局专用）
      ]
    })

    // 监听节点悬停事件 - 显示 Tooltip
    graph.on('node:mouseenter', (evt) => {
      const item = evt.item
      const model = item.getModel()
      const color = getNodeColor(model.role)
      const icon = getRoleIcon(model.role)
      const roleLabel = getRoleLabel(model.role)
      const caps = model.capabilities || []
      const capText = caps.length > 0 ? caps.join('、') : '无'

      // 显示 Tooltip
      const tooltip = document.getElementById('g-org-tooltip')
      if (tooltip && evt.canvas) {
        tooltip.innerHTML = `
          <div class="tooltip-header" style="background: ${color};">
            <span class="tooltip-icon">${icon}</span>
            <span class="tooltip-title">${model.name}</span>
          </div>
          <div class="tooltip-info">
            <div class="tooltip-role">
              <span class="tooltip-label">角色：</span>
              <span style="color: ${color}; font-weight: bold;">${icon} ${roleLabel}</span>
            </div>
            <div class="tooltip-skills">
              <span class="tooltip-label">技能：</span>
              <span>${capText}</span>
            </div>
          </div>
        `
        tooltip.style.display = 'block'
        // 获取容器位置
        const containerRect = container.getBoundingClientRect()
        tooltip.style.left = (containerRect.left + evt.canvas.x + 20) + 'px'
        tooltip.style.top = (containerRect.top + evt.canvas.y + 20) + 'px'
      }
    })

    graph.on('node:mouseleave', () => {
      // 隐藏 Tooltip
      const tooltip = document.getElementById('g6-org-tooltip')
      if (tooltip) {
        tooltip.style.display = 'none'
      }
    })

    graph.on('node:drag', () => {
      const tooltip = document.getElementById('g6-org-tooltip')
      if (tooltip) {
        tooltip.style.display = 'none'
      }
    })

    isGraphReady.value = true
    await updateGraph()

    // 监听窗口大小变化
    window.addEventListener('resize', handleResize)
  } catch (error) {
    console.error('初始化 G6 图表失败:', error)
  }
}

/**
 * 更新图表数据
 */
const updateGraph = async () => {
  if (!graph) {
    console.log('图表实例未初始化')
    return
  }

  if (!props.chartData) {
    console.log('图表数据为空')
    return
  }

  const { nodes, links } = props.chartData

  console.log('更新图表(G6)，节点数量:', nodes?.length, '连线数量:', links?.length)

  if (!nodes || nodes.length === 0) {
    console.log('节点数组为空')
    return
  }

  // 转换数据格式：将 userId 映射为 id
  const transformedData = {
    nodes: nodes.map(node => {
      const icon = getRoleIcon(node.role)
      return {
        id: node.userId,
        data: {
          name: node.name,
          role: node.role,
          level: node.level,
          capabilities: node.capabilities
        },
        label: `${icon} ${node.name}`,  // 添加 label 字段用于显示
        cluster: node.role  // 按 role 分组：Boss, Manager, Worker
      }
    }),
    edges: (links || []).map(link => ({
      source: link.source,
      target: link.target
    }))
  }

  console.log('========== 转换后的图表数据(G6) ==========')
  console.log('节点数量:', transformedData.nodes.length)
  console.log('节点列表:', transformedData.nodes.map(n => `${n.id} (${n.name})`))
  console.log('连线数量:', transformedData.edges.length)
  console.log('连线列表:', transformedData.edges.map(l => `${l.source} -> ${l.target}`))

  try {
    // G6 5.x 使用 setData 方法
    await graph.setData(transformedData)
    await graph.render()

    // 渲染后重新创建 UI 元素（因为 setData 可能会清空容器）
    const container = chartRef.value
    if (container) {
      createUIElements(container)
    }

    // 渲染后聚焦到 Boss 节点并调整视图
    graph.once('afterrender', () => {
      // 聚焦到 Boss 节点
      graph.focusItem('human-001', {
        duration: 500,
        animate: true,
        animateCfg: {
          duration: 500,
          easing: 'easeCubic'
        }
      })
    })
  } catch (error) {
    console.error('更新 G6 图表数据失败:', error)
  }
}

/**
 * 处理窗口大小变化
 */
const handleResize = () => {
  if (graph) {
    setTimeout(() => {
      graph.fitCenter()
    }, 100)
  }
}

// 监听图表数据变化
watch(() => props.chartData, () => {
  if (isGraphReady.value) {
    updateGraph()
  }
}, { deep: true })

onMounted(() => {
  initGraph()
})

onUnmounted(() => {
  window.removeEventListener('resize', handleResize)
  if (graph) {
    graph.destroy()
    graph = null
  }
})
</script>

<style scoped>
.organization-chart-g6 {
  width: 100%;
  height: 100%;
}

.chart-container {
  width: 100%;
  height: 650px;
  background: #fafafa;
  border-radius: 4px;
  position: relative;
  overflow: hidden;
}

/* 图例样式 */
:deep(.g6-legend) {
  position: absolute;
  top: 60px;
  left: 20px;
  background: rgba(255, 255, 255, 0.98);
  padding: 14px 18px;
  border-radius: 8px;
  box-shadow: 0 4px 12px rgba(0, 0, 0, 0.15);
  font-size: 13px;
  z-index: 100;
  pointer-events: none;
  border: 1px solid rgba(0, 0, 0, 0.1);
}

:deep(.legend-title) {
  font-weight: bold;
  margin-bottom: 10px;
  color: #333;
  font-size: 14px;
}

:deep(.legend-item) {
  display: flex;
  align-items: center;
  margin-bottom: 8px;
  padding: 4px 0;
}

:deep(.legend-item:last-child) {
  margin-bottom: 0;
}

:deep(.legend-text) {
  margin-left: 8px;
  color: #555;
  font-weight: 500;
}

:deep(.legend-icon) {
  display: inline-block;
  width: 14px;
  height: 14px;
  border-radius: 50%;
  margin-right: 0;
  border: 2px solid #fff;
  box-shadow: 0 2px 4px rgba(0, 0, 0, 0.2);
}

:deep(.legend-icon.boss) {
  background: #ff4757;
  border-width: 3px;
  box-shadow: 0 2px 6px rgba(255, 71, 87, 0.4);
}

:deep(.legend-icon.manager) {
  background: #ffa502;
  border-width: 2px;
  box-shadow: 0 2px 6px rgba(255, 165, 2, 0.4);
}

:deep(.legend-icon.worker) {
  background: #2ed573;
  border-width: 2px;
  box-shadow: 0 2px 6px rgba(46, 213, 115, 0.4);
}

/* 标题样式 */
:deep(.g6-title) {
  position: absolute;
  top: 10px;
  left: 50%;
  transform: translateX(-50%);
  font-size: 18px;
  font-weight: bold;
  color: #333;
  z-index: 100;
  pointer-events: none;
  text-shadow: 0 1px 3px rgba(255, 255, 255, 0.8);
}

/* Tooltip 样式 */
:deep(.g6-tooltip) {
  position: fixed;
  padding: 0;
  background: rgba(255, 255, 255, 0.98);
  color: #333;
  border-radius: 8px;
  font-size: 13px;
  min-width: 220px;
  z-index: 1000;
  pointer-events: none;
  box-shadow: 0 4px 16px rgba(0, 0, 0, 0.2);
  border: 1px solid rgba(0, 0, 0, 0.1);
  overflow: hidden;
}

:deep(.tooltip-header) {
  padding: 10px 14px;
  color: #fff;
  font-weight: bold;
  font-size: 14px;
  display: flex;
  align-items: center;
  gap: 8px;
}

:deep(.tooltip-icon) {
  font-size: 18px;
}

:deep(.tooltip-title) {
  flex: 1;
}

:deep(.tooltip-info) {
  padding: 12px 14px;
}

:deep(.tooltip-role),
:deep(.tooltip-skills) {
  margin-bottom: 8px;
  line-height: 1.6;
}

:deep(.tooltip-role:last-child),
:deep(.tooltip-skills:last-child) {
  margin-bottom: 0;
}

:deep(.tooltip-label) {
  color: #666;
  margin-right: 4px;
  font-weight: 500;
}

/* 兼容旧版 tooltip */
:deep(.tooltip-name) {
  font-weight: bold;
  font-size: 14px;
  margin-bottom: 6px;
}
</style>
