<template>
  <div class="organization-chart">
    <div ref="chartRef" class="chart-container"></div>
  </div>
</template>

<script setup>
import { ref, onMounted, onUnmounted, watch } from 'vue'
import * as echarts from 'echarts'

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
let chartInstance = null

/**
 * 根据角色获取节点大小
 */
const getSymbolSize = (role) => {
  const sizeMap = {
    'Boss': 80,
    'Manager': 60,
    'Worker': 45
  }
  return sizeMap[role] || 45
}

/**
 * 根据角色获取节点颜色
 */
const getNodeColor = (role) => {
  const colorMap = {
    'Boss': '#f56c6c',
    'Manager': '#e6a23c',
    'Worker': '#67c23a'
  }
  return colorMap[role] || '#409eff'
}

/**
 * 初始化图表
 */
const initChart = () => {
  if (!chartRef.value) return

  chartInstance = echarts.init(chartRef.value)
  updateChart()

  // 监听窗口大小变化
  window.addEventListener('resize', handleResize)
}

/**
 * 更新图表数据
 */
const updateChart = () => {
  if (!chartInstance) {
    console.log('图表实例未初始化')
    return
  }

  if (!props.chartData) {
    console.log('图表数据为空')
    return
  }

  const { nodes, links } = props.chartData

  console.log('更新图表，节点数量:', nodes?.length, '连线数量:', links?.length)

  if (!nodes || nodes.length === 0) {
    console.log('节点数组为空')
    return
  }

  // 转换节点数据格式
  // ECharts graph系列通过name字段匹配links的source/target
  // 所以这里将name设置为userId，displayName存储实际名称用于显示
  const graphNodes = nodes.map(node => {
    const color = getNodeColor(node.role)
    const size = getSymbolSize(node.role)
    return {
      id: node.userId,
      name: node.userId,          // 使用userId作为name用于匹配
      displayName: node.name,      // 实际显示的名称
      role: node.role,
      capabilities: node.capabilities || [],
      value: 1,                  // 默认值
      symbolSize: size,
      itemStyle: {
        color: color
      }
    }
  })

  // 转换连线数据格式 - 直接使用ID
  const graphLinks = (links || []).map(link => ({
    source: link.source,
    target: link.target
  }))

  console.log('========== 图表数据 ==========')
  console.log('节点数量:', graphNodes.length)
  console.log('节点列表:', graphNodes.map(n => `${n.name} (${n.displayName})`))
  console.log('连线数量:', graphLinks.length)
  console.log('连线列表:', graphLinks.map(l => `${l.source} -> ${l.target}`))

  const option = {
    title: {
      text: 'AI研发团队组织架构',
      left: 'center',
      top: 10,
      textStyle: {
        fontSize: 20,
        fontWeight: 'bold',
        color: '#333'
      }
    },
    tooltip: {
      trigger: 'item',
      formatter: (params) => {
        if (params.dataType === 'node') {
          const data = params.data
          const caps = data.capabilities || []
          const capText = caps.length > 0 ? caps.join('、') : '无'
          const name = data.displayName || data.name
          return `
            <div style="padding: 8px; min-width: 200px;">
              <div style="font-weight: bold; font-size: 14px; margin-bottom: 6px;">${name}</div>
              <div style="font-size: 12px; color: #666;">
                <div>角色：<span style="color: ${getNodeColor(data.role)}">${data.role}</span></div>
                <div>技能：${capText}</div>
              </div>
            </div>
          `
        } else if (params.dataType === 'edge') {
          return '管理关系'
        }
        return ''
      }
    },
    legend: [],
    series: [
      {
        type: 'graph',
        layout: 'force',
        data: graphNodes,
        links: graphLinks,
        roam: true,
        scaleLimit: {
          min: 0.1,
          max: 5
        },
        label: {
          show: true,
          position: 'right',
          color: '#333',
          fontSize: 11,
          formatter: function(params) {
            return params.data.displayName || params.data.name
          }
        },
        lineStyle: {
          color: '#999',
          curveness: 0.3,
          width: 2,
          type: 'solid',
          opacity: 0.6
        },
        edgeSymbol: ['none', 'arrow'],  // 连线末端添加箭头
        edgeSymbolSize: [4, 10],         // 箭头大小
        emphasis: {
          focus: 'adjacency',
          lineStyle: {
            width: 3
          }
        },
        force: {
          repulsion: 600,         // 增加斥力，让节点之间距离更大
          edgeLength: [150, 300], // 增加连线长度范围
          gravity: 0.05,          // 减小引力，让节点更分散
          friction: 0.6,
          layoutAnimation: true
        }
      }
    ]
  }

  chartInstance.setOption(option, true)

  // 调试：检查渲染结果
  setTimeout(() => {
    const option2 = chartInstance.getOption()
    console.log('ECharts中的节点数量:', option2.series[0].data.length)
    console.log('ECharts中的连线数量:', option2.series[0].links.length)
  }, 1000)
}

/**
 * 处理窗口大小变化
 */
const handleResize = () => {
  if (chartInstance) {
    chartInstance.resize()
  }
}

// 监听图表数据变化
watch(() => props.chartData, () => {
  updateChart()
}, { deep: true, immediate: true })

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
.organization-chart {
  width: 100%;
  height: 100%;
}

.chart-container {
  width: 100%;
  height: 650px;
  background: #fafafa;
  border-radius: 4px;
}
</style>
