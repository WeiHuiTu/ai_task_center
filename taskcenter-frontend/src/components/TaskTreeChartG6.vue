<template>
  <div class="task-tree-chart-g6">
    <div ref="chartRef" class="chart-container"></div>
  </div>
</template>

<script setup>
import { ref, onMounted, onUnmounted, watch, nextTick } from 'vue'
import { Graph } from '@antv/g6'

const props = defineProps({
  graphData: {
    type: Object,
    required: true,
    default: () => ({})
  }
})

const emit = defineEmits(['node-click'])

const chartRef = ref(null)
const isGraphReady = ref(false)
let graph = null

// 保存后端原始节点数据，用于点击事件查找
let originalNodesData = []

/**
 * 判断节点是否为根节点
 */
const isRootNode = (node) => {
  return !node.parentId
}

/**
 * 判断节点是否有子节点
 */
const hasChildrenNodes = (node, links) => {
  return links.some(link => link.source === node.taskId)
}

/**
 * 将后端图数据转换为 G6 格式
 */
const convertToG6Data = (graphData) => {
  if (!graphData || !graphData.nodes || !graphData.links) {
    return { nodes: [], edges: [] }
  }

  // 保存原始节点数据
  originalNodesData = [...graphData.nodes]

  const { nodes: backendNodes, links: backendLinks } = graphData

  // 转换节点数据
  const nodes = backendNodes.map(node => {
    const isRoot = isRootNode(node)
    const hasChildren = hasChildrenNodes(node, backendLinks)

    // 根据节点类型设置大小
    let size = 40
    if (isRoot) {
      size = 55
    } else if (hasChildren) {
      size = 40
    } else {
      size = 35
    }

    const progress = node.progressPercentage || 0
    const assignee = node.currentAssignee || ''

    // 构建 badges
    const badges = []

    // 右上角：进度
    if (progress > 0 || node.status === 'IN_PROGRESS' || node.status === 'COMPLETED') {
      // 100% 显示为 √
      const progressText = progress >= 100 ? '√' : `${progress}%`
      badges.push({
        text: progressText,
        placement: 'right-top',
        color: progress >= 100 ? '#67c23a' : progress >= 50 ? '#409eff' : '#E6A23C'
      })
    }

    // 左上角：执行人
    if (assignee && assignee !== '-') {
      // 提取用户名的简写（取第一个字符或 '-' 后的部分）
      const shortName = assignee.split('-')[0].trim().substring(0, 4)
      badges.push({
        text: shortName,
        placement: 'left-top',
        color: '#909399'
      })
    }

    return {
      id: node.taskId,
      label: node.title,
      data: {
        taskId: node.taskId,
        taskCode: node.taskCode,
        title: node.title,
        description: node.description,
        parentId: node.parentId,
        status: node.status,
        progress: progress,
        assignee: assignee,
        createdBy: node.createdBy,
        executionMode: node.executionMode,
        completedChildCount: node.completedChildCount,
        totalChildCount: node.totalChildCount
      },
      style: {
        size: size,
        fill: '#5B8FF9',
        stroke: isRoot ? '#FFD700' : '#fff',
        strokeWidth: isRoot ? 4 : 2,
        // 标签样式
        labelText: node.title,
        labelPlacement: 'bottom',
        labelFill: '#333',
        labelFontSize: isRoot ? 14 : 12,
        labelFontWeight: isRoot ? 'bold' : 'normal',
        labelMaxWidth: 200,
        labelWordWrap: true,
        labelBackground: true,
        labelBackgroundFill: 'rgba(255, 255, 255, 0.85)',
        labelBackgroundRadius: 4,
        labelPadding: 4,
        // Badges 样式
        badges: badges,
        badgeFontSize: 10,
        badgePadding: [2, 6],
        badgeLineWidth: 1,
        badgeStroke: '#fff',
        badgeFill: '#fff'
      }
    }
  })

  // 转换边数据
  const edges = backendLinks.map(link => ({
    id: `${link.source}-${link.target}`,
    source: link.source,
    target: link.target,
    label: link.relation || '父子关系',
    style: {
      stroke: '#999',
      lineWidth: 2,
      endArrow: true,
      labelText: link.relation || '父子关系',
      labelFill: '#666',
      labelFontSize: 11,
      labelFontWeight: 'normal',
      labelBackground: true,
      labelBackgroundFill: 'rgba(255, 255, 255, 0.9)',
      labelBackgroundRadius: 3,
      labelPadding: 3,
      labelAutoRotate: true
    }
  }))

  return { nodes, edges }
}

/**
 * 初始化图表
 */
const initGraph = async () => {
  await nextTick()
  if (!chartRef.value) return

  const width = chartRef.value.scrollWidth || 800
  const height = chartRef.value.scrollHeight || 700

  const container = chartRef.value

  // 清空容器
  container.innerHTML = ''

  // 创建 Tooltip 容器
  const tooltipContainer = document.createElement('div')
  tooltipContainer.id = 'g6-tooltip'
  tooltipContainer.className = 'g6-tooltip'
  tooltipContainer.style.display = 'none'
  container.appendChild(tooltipContainer)

  try {
    graph = new Graph({
      container: container,
      width,
      height,
      autoFit: 'view',
      autoResize: true,
      padding: 30,
      node: {
        style: {
          size: 40,
          fill: '#5B8FF9',
          stroke: '#fff',
          lineWidth: 2,
          labelText: (d) => d.label || d.id,
          labelPlacement: 'bottom',
          labelFill: '#333',
          labelFontSize: 12,
          labelFontWeight: 'normal',
          labelMaxWidth: 200,
          labelWordWrap: true,
          labelBackground: true,
          labelBackgroundFill: 'rgba(255, 255, 255, 0.8)',
          labelBackgroundRadius: 4,
          labelPadding: 4,
          // Badges 默认样式
          badgeFontSize: 10,
          badgePadding: [2, 6],
          badgeLineWidth: 1,
          badgeStroke: '#fff',
          badgeFill: '#fff'
        }
      },
      edge: {
        style: {
          stroke: '#999',
          lineWidth: 2,
          endArrow: true,
          labelText: (d) => d.label || '父子关系',
          labelFill: '#666',
          labelFontSize: 11,
          labelFontWeight: 'normal',
          labelBackground: true,
          labelBackgroundFill: 'rgba(255, 255, 255, 0.9)',
          labelBackgroundRadius: 3,
          labelPadding: 3,
          labelAutoRotate: true
        }
      },
      layout: {
        type: 'radial',
        nodeSize: 50,
        unitRadius: 180,
        linkDistance: 250,
        preventOverlap: true
      },
      behaviors: [
        'zoom-canvas',
        'drag-canvas',
        'drag-element'
      ]
    })

    // 监听节点点击事件
    graph.on('node:click', (evt) => {
      const target = evt.target
      if (!target || !target.id) return

      const targetId = target.id

      // 从原始节点数据中查找完整信息
      const originalNode = originalNodesData.find(n => n.taskId === targetId)

      if (originalNode) {
        const nodeData = {
          ...originalNode,
          id: targetId
        }
        console.log('节点点击 - 传递数据:', nodeData)
        emit('node-click', nodeData)
      } else {
        console.warn('未找到节点数据，taskId:', targetId)
      }
    })

    // 监听节点悬停事件 - 显示 Tooltip
    graph.on('node:mouseenter', (evt) => {
      const target = evt.target
      if (!target || !target.id) return

      const targetId = target.id
      const graphData = graph.getData()
      const node = graphData.nodes.find(n => n.id === targetId)

      if (!node) return

      const model = node.data || {}
      const label = node.label || model.title || targetId

      // 显示 Tooltip
      const tooltip = document.getElementById('g6-tooltip')
      if (tooltip && evt.canvas) {
        const progress = model.progress || 0
        const progressColor = progress >= 100 ? '#67c23a' : progress >= 50 ? '#409eff' : '#E6A23C'

        tooltip.innerHTML = `
          <div class="tooltip-name">${label}</div>
          <div class="tooltip-info">
            <div>编号：${model.taskCode || '-'}</div>
            <div class="tooltip-progress">
              <span>进度：</span>
              <span style="color: ${progressColor}; font-weight: bold;">${progress}%</span>
            </div>
            <div class="tooltip-progress-bar">
              <div class="tooltip-progress-fill" style="width: ${progress}%; background: ${progressColor};"></div>
            </div>
            <div>执行人：${model.assignee || '-'}</div>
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
      const tooltip = document.getElementById('g6-tooltip')
      if (tooltip) {
        tooltip.style.display = 'none'
      }
    })

    graph.on('node:drag', () => {
      const tooltip = document.getElementById('g6-tooltip')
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
  if (!graph || !props.graphData) return

  const data = convertToG6Data(props.graphData)

  console.log('任务树图表 - 节点数量:', data.nodes.length, '连线数量:', data.edges.length)

  try {
    await graph.setData(data)
    await graph.render()

    // 渲染后自动适应视图并居中
    setTimeout(() => {
      graph.fitCenter()
    }, 100)
  } catch (error) {
    console.error('更新图表数据失败:', error)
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

// 监听数据变化
watch(() => props.graphData, () => {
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
.task-tree-chart-g6 {
  width: 100%;
  height: 100%;
}

.chart-container {
  width: 100%;
  height: 100%;
  min-height: 700px;
  background: #fafafa;
  border-radius: 4px;
  position: relative;
  overflow: hidden;
}

/* Tooltip 样式 */
:deep(.g6-tooltip) {
  position: fixed;
  padding: 10px;
  background: rgba(0, 0, 0, 0.85);
  color: #fff;
  border-radius: 6px;
  font-size: 12px;
  min-width: 200px;
  z-index: 1000;
  pointer-events: none;
}

:deep(.tooltip-name) {
  font-weight: bold;
  font-size: 14px;
  margin-bottom: 8px;
}

:deep(.tooltip-info) div {
  font-size: 12px;
  margin-bottom: 4px;
}

:deep(.tooltip-progress) {
  display: flex;
  align-items: center;
  gap: 4px;
}

:deep(.tooltip-progress-bar) {
  width: 100%;
  height: 6px;
  background: #E8E8E8;
  border-radius: 3px;
  overflow: hidden;
  margin-top: 4px;
  margin-bottom: 8px;
}

:deep(.tooltip-progress-fill) {
  height: 100%;
  border-radius: 3px;
  transition: width 0.3s ease;
}
</style>
