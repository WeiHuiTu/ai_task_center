<template>
  <div class="task-tree-chart">
    <div ref="chartRef" class="chart-container"></div>
  </div>
</template>

<script setup>
import { ref, onMounted, onUnmounted, watch } from 'vue'
import * as echarts from 'echarts'

const props = defineProps({
  graphData: {
    type: Object,
    required: true,
    default: () => ({})
  }
})

const emit = defineEmits(['node-click'])

const chartRef = ref(null)
let chartInstance = null

/**
 * 根据状态获取颜色
 */
const getStatusColor = (status) => {
  const colorMap = {
    'DRAFT': '#909399',
    'READY': '#67c23a',
    'IN_PROGRESS': '#409eff',
    'COMPLETED': '#67c23a',
    'FAILED': '#f56c6c',
    'CANCELLED': '#909399'
  }
  return colorMap[status] || '#909399'
}

/**
 * 判断节点类型
 * @param {Object} node - 节点对象
 * @param {boolean} isRoot - 是否为根节点
 * @returns {string} 节点类型：'root' | 'branch' | 'leaf'
 */
const getNodeType = (node, isRoot) => {
  if (isRoot) return 'root'

  const hasChildren = node.children && node.children.length > 0
  if (hasChildren) return 'branch'

  return 'leaf'
}

/**
 * 根据节点类型获取形状
 * @param {string} nodeType - 节点类型
 * @returns {string} ECharts symbol
 */
const getSymbolByType = (nodeType) => {
  const symbolMap = {
    'root': 'diamond',    // 根节点 - 菱形
    'branch': 'rect',     // 中间节点 - 矩形
    'leaf': 'circle'      // 叶子节点 - 圆形
  }
  return symbolMap[nodeType] || 'circle'
}

/**
 * 根据节点类型获取大小
 * @param {string} nodeType - 节点类型
 * @returns {number} 节点大小
 */
const getSymbolSizeByType = (nodeType) => {
  const sizeMap = {
    'root': 80,    // 根节点最大
    'branch': 60,  // 中间节点中等
    'leaf': 40     // 叶子节点最小
  }
  return sizeMap[nodeType] || 40
}

/**
 * 获取节点类型文本
 * @param {string} nodeType - 节点类型
 * @returns {string} 类型文本
 */
const getNodeTypeText = (nodeType) => {
  const textMap = {
    'root': '[根]',
    'branch': '[干]',
    'leaf': '[叶]'
  }
  return textMap[nodeType] || ''
}

/**
 * 获取节点类型图标
 * @param {string} nodeType - 节点类型
 * @returns {string} emoji图标
 */
const getNodeTypeIcon = (nodeType) => {
  const iconMap = {
    'root': '🌳',
    'branch': '🌿',
    'leaf': '🍃'
  }
  return iconMap[nodeType] || ''
}

/**
 * 将后端图数据转换为ECharts graph格式
 * 直接映射字段，不需要遍历树结构
 */
const convertToGraphData = (graphData) => {
  if (!graphData || !graphData.nodes || !graphData.links) {
    return { nodes: [], links: [] }
  }

  const { nodes: backendNodes, links: backendLinks } = graphData

  // 转换节点数据
  const nodes = backendNodes.map(node => {
    // 判断节点类型：根节点(没有parentId)或中间节点(有children)或叶子节点
    const hasChildren = backendLinks.some(link => link.source === node.taskId)
    const isRoot = !node.parentId

    let nodeType
    if (isRoot) {
      nodeType = 'root'
    } else if (hasChildren) {
      nodeType = 'branch'
    } else {
      nodeType = 'leaf'
    }

    const symbol = getSymbolByType(nodeType)

    return {
      id: node.taskId,
      name: node.taskId,
      displayName: node.title,
      taskCode: node.taskCode,
      taskId: node.taskId,
      title: node.title,
      nodeType: nodeType,
      status: node.status,
      progress: node.progressPercentage || 0,
      assignee: node.currentAssignee || '-',
      symbolSize: getSymbolSizeByType(nodeType),
      symbol: symbol,
      itemStyle: {
        color: getStatusColor(node.status),
        borderColor: nodeType === 'root' ? '#FFD700' : '#fff',
        borderWidth: nodeType === 'root' ? 3 : 2
      },
      label: {
        show: true,
        position: 'bottom',
        color: nodeType === 'root' ? '#FFD700' : '#333',
        fontSize: nodeType === 'root' ? 13 : 11,
        fontWeight: nodeType === 'root' ? 'bold' : 'normal',
        formatter: function(params) {
          const name = params.data.displayName
          const progress = params.data.progress
          const type = params.data.nodeType
          const typeText = getNodeTypeText(type)
          return `${typeText} ${name}\n${progress}%`
        }
      }
    }
  })

  // 转换链接数据，保留label信息
  const links = backendLinks.map(link => ({
    source: link.source,
    target: link.target,
    label: link.label || '父子关系',  // 关系描述
    relation: link.relation || 'PARENT_OF'
  }))

  return { nodes, links }
}

/**
 * 初始化图表
 */
const initChart = () => {
  if (!chartRef.value) return

  chartInstance = echarts.init(chartRef.value)
  updateChart()

  window.addEventListener('resize', handleResize)
}

/**
 * 更新图表数据
 */
const updateChart = () => {
  if (!chartInstance || !props.graphData) return

  const { nodes, links } = convertToGraphData(props.graphData)

  console.log('任务树图表 - 节点数量:', nodes.length, '连线数量:', links.length)

  // 创建节点ID到节点的映射，供tooltip使用
  const nodeMap = new Map()
  nodes.forEach(node => nodeMap.set(node.taskId, node))

  const option = {
    title: {
      text: '任务树结构图',
      left: 'center',
      top: 10,
      textStyle: {
        fontSize: 18,
        fontWeight: 'bold',
        color: '#333'
      }
    },
    legend: {
      data: [
        {
          name: '🌳 根节点',
          icon: 'diamond',
          textStyle: { color: '#FFD700', fontWeight: 'bold' }
        },
        {
          name: '🌿 中间节点',
          icon: 'rect',
          textStyle: { color: '#409eff' }
        },
        {
          name: '🍃 叶子节点',
          icon: 'circle',
          textStyle: { color: '#67c23a' }
        }
      ],
      top: 45,
      left: 'center',
      itemWidth: 20,
      itemHeight: 20,
      itemGap: 20
    },
    tooltip: {
      trigger: 'item',
      formatter: (params) => {
        if (params.dataType === 'node') {
          const data = params.data
          const nodeType = data.nodeType || 'leaf'
          const nodeTypeText = {
            'root': '🌳 根节点',
            'branch': '🌿 中间节点',
            'leaf': '🍃 叶子节点'
          }[nodeType] || '节点'

          return `
            <div style="padding: 8px; min-width: 200px;">
              <div style="font-weight: bold; font-size: 14px; margin-bottom: 6px; color: #FFD700;">
                ${nodeTypeText}
              </div>
              <div style="font-weight: bold; font-size: 14px; margin-bottom: 6px;">${data.displayName}</div>
              <div style="font-size: 12px; color: #666;">
                <div>编号：${data.taskCode}</div>
                <div>状态：${data.status}</div>
                <div>进度：${data.progress}%</div>
                <div>执行人：${data.assignee}</div>
              </div>
            </div>
          `
        } else if (params.dataType === 'edge') {
          // 显示关系标签
          const label = params.data.label || '父子关系'
          const sourceNode = nodeMap.get(params.data.source)
          const targetNode = nodeMap.get(params.data.target)

          return `
            <div style="padding: 6px; min-width: 150px;">
              <div style="font-size: 13px; color: #409eff; font-weight: bold; margin-bottom: 4px;">
                ${label}
              </div>
              <div style="font-size: 11px; color: #666;">
                <div>${sourceNode?.displayName || params.data.source} ➜</div>
                <div>${targetNode?.displayName || params.data.target}</div>
              </div>
            </div>
          `
        }
        return ''
      }
    },
    series: [
      {
        type: 'graph',
        layout: 'force',
        data: nodes,
        links: links,
        roam: true,
        scaleLimit: {
          min: 0.3,
          max: 3
        },
        label: {
          show: true,
          position: 'bottom',
          color: '#333',
          fontSize: 11
        },
        labelLayout: {
          hideOverlap: true
        },
        lineStyle: {
          color: '#999',
          curveness: 0.3,
          width: 2,
          opacity: 0.6
        },
        edgeLabel: {
          show: true,
          fontSize: 10,
          color: '#666',
          formatter: (params) => {
            // 显示关系标签
            return params.data.label || ''
          }
        },
        edgeSymbol: ['none', 'arrow'],
        edgeSymbolSize: [4, 10],
        emphasis: {
          focus: 'adjacency',
          lineStyle: {
            width: 3
          },
          itemStyle: {
            shadowBlur: 10,
            shadowColor: 'rgba(0, 0, 0, 0.3)'
          }
        },
        force: {
          repulsion: 500,
          edgeLength: [100, 200],
          gravity: 0.1,
          friction: 0.6
        }
      }
    ]
  }

  chartInstance.setOption(option, true)

  // 绑定点击事件
  chartInstance.off('click')
  chartInstance.on('click', (params) => {
    if (params.dataType === 'node') {
      emit('node-click', params.data)
    }
  })
}

/**
 * 处理窗口大小变化
 */
const handleResize = () => {
  if (chartInstance) {
    chartInstance.resize()
  }
}

// 监听数据变化
watch(() => props.graphData, () => {
  updateChart()
}, { deep: true })

onMounted(() => {
  initChart()
})

onUnmounted(() => {
  if (chartInstance) {
    chartInstance.dispose()
    chartInstance = null
  }
  window.removeEventListener('resize', handleResize)
})
</script>

<style scoped>
.task-tree-chart {
  width: 100%;
  height: 100%;
}

.chart-container {
  width: 100%;
  height: 700px;
  background: #fafafa;
  border-radius: 4px;
}
</style>
