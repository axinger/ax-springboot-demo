<template>
  <div class="page-container">
    <div class="page-header">
      <h2>流程设计器</h2>
      <p class="header-desc">通过拖拽方式设计审批流程，支持审批节点、条件分支、会签、或签等</p>
    </div>

    <div class="designer-container">
      <!-- 左侧节点面板 -->
      <div class="node-panel">
        <div class="panel-title">流程节点</div>
        <div class="node-list">
          <div class="node-item" draggable="true" @dragstart="handleDragStart($event, 'start')">
            <el-icon><VideoPlay /></el-icon>
            <span>开始节点</span>
          </div>
          <div class="node-item" draggable="true" @dragstart="handleDragStart($event, 'approval')">
            <el-icon><User /></el-icon>
            <span>审批节点</span>
          </div>
          <div class="node-item" draggable="true" @dragstart="handleDragStart($event, 'condition')">
            <el-icon><Connection /></el-icon>
            <span>条件分支</span>
          </div>
          <div class="node-item" draggable="true" @dragstart="handleDragStart($event, 'cc')">
            <el-icon><Message /></el-icon>
            <span>抄送节点</span>
          </div>
          <div class="node-item" draggable="true" @dragstart="handleDragStart($event, 'end')">
            <el-icon><VideoPause /></el-icon>
            <span>结束节点</span>
          </div>
        </div>

        <div class="panel-title" style="margin-top: 20px;">示例流程</div>
        <div class="sample-list">
          <el-button size="small" @click="loadSample('expense')">费用报销审批</el-button>
          <el-button size="small" @click="loadSample('leave')">请假审批</el-button>
          <el-button size="small" @click="loadSample('countersign')">项目会签</el-button>
        </div>
      </div>

      <!-- 中间画布 -->
      <div class="canvas-container" ref="canvasRef" @drop="handleDrop" @dragover.prevent>
        <div v-if="nodes.length === 0" class="canvas-empty">
          <el-empty description="从左侧拖拽节点到此处开始设计流程">
            <template #image>
              <el-icon :size="80" color="#c0c4cc"><Edit /></el-icon>
            </template>
          </el-empty>
        </div>

        <div v-else class="flow-canvas">
          <div
            v-for="(node, index) in nodes"
            :key="node.id"
            class="flow-node"
            :class="`flow-node-${node.type}`"
            :style="{ left: node.x + 'px', top: node.y + 'px' }"
            @click="selectNode(node)"
          >
            <div class="node-icon">
              <el-icon><component :is="getNodeIcon(node.type)" /></el-icon>
            </div>
            <div class="node-label">{{ node.label }}</div>
            <div class="node-actions" v-if="selectedNode?.id === node.id">
              <el-icon class="action-icon" @click.stop="removeNode(index)"><Delete /></el-icon>
            </div>
            <!-- 连接点 -->
            <div class="node-port node-port-bottom" @mousedown="startConnect($event, node)"></div>
            <div class="node-port node-port-top"></div>
          </div>

          <!-- 连线 -->
          <svg class="flow-edges">
            <line
              v-for="edge in edges"
              :key="edge.id"
              :x1="edge.x1"
              :y1="edge.y1"
              :x2="edge.x2"
              :y2="edge.y2"
              stroke="#409eff"
              stroke-width="2"
              marker-end="url(#arrowhead)"
            />
            <defs>
              <marker id="arrowhead" markerWidth="10" markerHeight="7" refX="9" refY="3.5" orient="auto">
                <polygon points="0 0, 10 3.5, 0 7" fill="#409eff" />
              </marker>
            </defs>
          </svg>
        </div>
      </div>

      <!-- 右侧属性面板 -->
      <div class="property-panel">
        <div class="panel-title">节点属性</div>
        <div v-if="selectedNode" class="property-form">
          <el-form :model="selectedNode" label-position="top" size="small">
            <el-form-item label="节点ID">
              <el-input v-model="selectedNode.id" disabled />
            </el-form-item>
            <el-form-item label="节点名称">
              <el-input v-model="selectedNode.label" placeholder="请输入节点名称" />
            </el-form-item>

            <!-- 审批节点属性 -->
            <template v-if="selectedNode.type === 'approval'">
              <el-form-item label="审批人类型">
                <el-select v-model="selectedNode.properties.assigneeType" placeholder="请选择">
                  <el-option label="指定用户" value="user" />
                  <el-option label="角色" value="role" />
                  <el-option label="部门" value="department" />
                  <el-option label="发起人上级" value="initiator_supervisor" />
                  <el-option label="自定义" value="custom" />
                </el-select>
              </el-form-item>
              <el-form-item label="审批人" v-if="selectedNode.properties.assigneeType !== 'initiator_supervisor'">
                <el-input v-model="selectedNode.properties.assigneeValue" placeholder="请输入审批人ID或角色ID" />
              </el-form-item>
              <el-form-item label="审批类型">
                <el-radio-group v-model="selectedNode.properties.approvalType">
                  <el-radio label="or">或签（一人同意即可）</el-radio>
                  <el-radio label="and">会签（全部同意）</el-radio>
                  <el-radio label="sequential">依次审批</el-radio>
                </el-radio-group>
              </el-form-item>
            </template>

            <!-- 条件节点属性 -->
            <template v-if="selectedNode.type === 'condition'">
              <el-form-item label="条件表达式">
                <el-input
                  v-model="selectedNode.conditionExpression"
                  type="textarea"
                  :rows="3"
                  placeholder="${amount >= 5000}"
                />
              </el-form-item>
              <div class="condition-tip">
                <el-alert type="info" :closable="false" show-icon>
                  <template #title>
                    使用流程变量构建条件表达式，例如：<br>
                    ${amount >= 5000}<br>
                    ${days >= 3}
                  </template>
                </el-alert>
              </div>
            </template>
          </el-form>
        </div>
        <el-empty v-else description="请选择一个节点" :image-size="60" />
      </div>
    </div>

    <!-- 底部操作栏 -->
    <div class="designer-footer">
      <el-form :model="processInfo" inline>
        <el-form-item label="流程KEY">
          <el-input v-model="processInfo.processKey" placeholder="请输入流程KEY" style="width: 200px" />
        </el-form-item>
        <el-form-item label="流程名称">
          <el-input v-model="processInfo.processName" placeholder="请输入流程名称" style="width: 200px" />
        </el-form-item>
        <el-form-item label="流程分类">
          <el-select v-model="processInfo.category" placeholder="请选择" style="width: 150px">
            <el-option label="财务" value="finance" />
            <el-option label="人事" value="hr" />
            <el-option label="项目" value="project" />
            <el-option label="行政" value="admin" />
          </el-select>
        </el-form-item>
      </el-form>
      <div class="footer-actions">
        <el-button @click="clearCanvas">清空画布</el-button>
        <el-button @click="previewJson">预览JSON</el-button>
        <el-button type="primary" @click="deployProcess" :loading="deploying">部署流程</el-button>
      </div>
    </div>

    <!-- JSON预览对话框 -->
    <el-dialog v-model="jsonDialogVisible" title="流程设计JSON" width="60%">
      <pre class="json-preview">{{ jsonPreview }}</pre>
      <template #footer>
        <el-button @click="jsonDialogVisible = false">关闭</el-button>
        <el-button type="primary" @click="copyJson">复制</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, reactive, computed } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { workflowApi } from '@/api/workflow'

const canvasRef = ref(null)
const nodes = ref([])
const edges = ref([])
const selectedNode = ref(null)
const jsonDialogVisible = ref(false)
const jsonPreview = ref('')
const deploying = ref(false)

const processInfo = reactive({
  processKey: '',
  processName: '',
  category: '',
})

let nodeIdCounter = 0
let edgeIdCounter = 0

// 拖拽开始
const handleDragStart = (event, type) => {
  event.dataTransfer.setData('nodeType', type)
}

// 拖拽放下
const handleDrop = (event) => {
  const type = event.dataTransfer.getData('nodeType')
  if (!type) return

  const rect = canvasRef.value.getBoundingClientRect()
  const x = event.clientX - rect.left - 60
  const y = event.clientY - rect.top - 25

  const node = {
    id: `${type}_${++nodeIdCounter}`,
    type,
    label: getDefaultLabel(type),
    x: Math.max(0, x),
    y: Math.max(0, y),
    properties: type === 'approval' ? {
      assigneeType: 'user',
      assigneeValue: '',
      approvalType: 'or',
    } : {},
    conditionExpression: '',
  }

  nodes.value.push(node)
  selectedNode.value = node

  // 自动连线
  if (nodes.value.length > 1) {
    const prevNode = nodes.value[nodes.value.length - 2]
    addEdge(prevNode, node)
  }
}

// 获取默认标签
const getDefaultLabel = (type) => {
  const labels = {
    start: '开始',
    approval: '审批节点',
    condition: '条件判断',
    cc: '抄送',
    end: '结束',
  }
  return labels[type] || type
}

// 获取节点图标
const getNodeIcon = (type) => {
  const icons = {
    start: 'VideoPlay',
    approval: 'User',
    condition: 'Connection',
    cc: 'Message',
    end: 'VideoPause',
  }
  return icons[type] || 'Circle'
}

// 添加连线
const addEdge = (source, target) => {
  const edge = {
    id: `edge_${++edgeIdCounter}`,
    sourceNodeId: source.id,
    targetNodeId: target.id,
    x1: source.x + 60,
    y1: source.y + 50,
    x2: target.x + 60,
    y2: target.y,
  }
  edges.value.push(edge)
}

// 选择节点
const selectNode = (node) => {
  selectedNode.value = node
}

// 删除节点
const removeNode = (index) => {
  const node = nodes.value[index]
  nodes.value.splice(index, 1)
  // 删除相关连线
  edges.value = edges.value.filter(
    e => e.sourceNodeId !== node.id && e.targetNodeId !== node.id
  )
  if (selectedNode.value?.id === node.id) {
    selectedNode.value = null
  }
}

// 开始连接
const startConnect = (event, node) => {
  // TODO: 实现手动连线
}

// 清空画布
const clearCanvas = () => {
  ElMessageBox.confirm('确定要清空画布吗？', '提示', {
    type: 'warning',
  }).then(() => {
    nodes.value = []
    edges.value = []
    selectedNode.value = null
    nodeIdCounter = 0
    edgeIdCounter = 0
  }).catch(() => {})
}

// 加载示例
const loadSample = async (type) => {
  try {
    let res
    if (type === 'expense') {
      res = await workflowApi.getSampleDesign()
    } else if (type === 'leave') {
      res = await workflowApi.getLeaveSampleDesign()
    } else {
      res = await workflowApi.getCountersignSampleDesign()
    }

    const design = res.data
    processInfo.processKey = design.processKey
    processInfo.processName = design.processName
    processInfo.category = design.category

    // 渲染节点
    nodes.value = []
    edges.value = []
    nodeIdCounter = 0
    edgeIdCounter = 0

    if (design.nodes) {
      design.nodes.forEach((node, index) => {
        nodes.value.push({
          ...node,
          x: 100,
          y: 50 + index * 100,
        })
        nodeIdCounter++
      })
    }

    if (design.edges) {
      design.edges.forEach(edge => {
        const source = nodes.value.find(n => n.id === edge.sourceNodeId)
        const target = nodes.value.find(n => n.id === edge.targetNodeId)
        if (source && target) {
          edges.value.push({
            ...edge,
            x1: source.x + 60,
            y1: source.y + 50,
            x2: target.x + 60,
            y2: target.y,
          })
          edgeIdCounter++
        }
      })
    }

    ElMessage.success('示例流程已加载')
  } catch (error) {
    ElMessage.error('加载示例失败')
  }
}

// 预览JSON
const previewJson = () => {
  const design = {
    processKey: processInfo.processKey,
    processName: processInfo.processName,
    category: processInfo.category,
    nodes: nodes.value.map(({ x, y, ...node }) => node),
    edges: edges.value.map(({ x1, y1, x2, y2, ...edge }) => edge),
  }
  jsonPreview.value = JSON.stringify(design, null, 2)
  jsonDialogVisible.value = true
}

// 复制JSON
const copyJson = () => {
  navigator.clipboard.writeText(jsonPreview.value).then(() => {
    ElMessage.success('已复制到剪贴板')
  })
}

// 部署流程
const deployProcess = async () => {
  if (!processInfo.processKey || !processInfo.processName) {
    ElMessage.warning('请填写流程KEY和名称')
    return
  }
  if (nodes.value.length === 0) {
    ElMessage.warning('请至少添加一个节点')
    return
  }

  try {
    deploying.value = true
    const design = {
      processKey: processInfo.processKey,
      processName: processInfo.processName,
      category: processInfo.category,
      nodes: nodes.value.map(({ x, y, ...node }) => node),
      edges: edges.value.map(({ x1, y1, x2, y2, ...edge }) => edge),
    }

    const res = await workflowApi.deployFromDesign(design)
    ElMessage.success(`流程部署成功！部署ID: ${res.data}`)
  } catch (error) {
    ElMessage.error('部署失败: ' + (error.message || '未知错误'))
  } finally {
    deploying.value = false
  }
}
</script>

<style lang="scss" scoped>
.page-container {
  display: flex;
  flex-direction: column;
  height: calc(100vh - 60px);
}

.page-header {
  padding: 16px 20px;
  background: #fff;
  border-bottom: 1px solid #ebeef5;

  h2 {
    margin: 0 0 4px 0;
    font-size: 18px;
  }

  .header-desc {
    margin: 0;
    font-size: 13px;
    color: #909399;
  }
}

.designer-container {
  display: flex;
  flex: 1;
  overflow: hidden;
}

.node-panel {
  width: 200px;
  background: #fff;
  border-right: 1px solid #ebeef5;
  padding: 16px;
  overflow-y: auto;

  .panel-title {
    font-size: 14px;
    font-weight: bold;
    color: #303133;
    margin-bottom: 12px;
    padding-bottom: 8px;
    border-bottom: 1px solid #ebeef5;
  }

  .node-list {
    .node-item {
      display: flex;
      align-items: center;
      padding: 10px 12px;
      margin-bottom: 8px;
      border: 1px dashed #dcdfe6;
      border-radius: 4px;
      cursor: grab;
      transition: all 0.2s;

      &:hover {
        border-color: #409eff;
        background: #ecf5ff;
      }

      .el-icon {
        margin-right: 8px;
        color: #409eff;
      }

      span {
        font-size: 13px;
      }
    }
  }

  .sample-list {
    display: flex;
    flex-direction: column;
    gap: 8px;
  }
}

.canvas-container {
  flex: 1;
  background: #fafafa;
  position: relative;
  overflow: auto;

  .canvas-empty {
    display: flex;
    align-items: center;
    justify-content: center;
    height: 100%;
  }

  .flow-canvas {
    position: relative;
    min-width: 100%;
    min-height: 100%;
  }

  .flow-node {
    position: absolute;
    width: 120px;
    padding: 10px;
    background: #fff;
    border: 2px solid #dcdfe6;
    border-radius: 8px;
    text-align: center;
    cursor: pointer;
    transition: all 0.2s;
    z-index: 2;

    &:hover {
      border-color: #409eff;
      box-shadow: 0 2px 12px rgba(64, 158, 255, 0.2);
    }

    &.selected {
      border-color: #409eff;
      box-shadow: 0 2px 12px rgba(64, 158, 255, 0.3);
    }

    .node-icon {
      font-size: 24px;
      color: #409eff;
      margin-bottom: 4px;
    }

    .node-label {
      font-size: 12px;
      color: #303133;
    }

    .node-actions {
      position: absolute;
      top: -10px;
      right: -10px;

      .action-icon {
        background: #f56c6c;
        color: #fff;
        border-radius: 50%;
        padding: 2px;
        cursor: pointer;

        &:hover {
          background: #f89898;
        }
      }
    }

    .node-port {
      position: absolute;
      width: 10px;
      height: 10px;
      background: #409eff;
      border-radius: 50%;
      cursor: crosshair;
    }

    .node-port-bottom {
      bottom: -5px;
      left: 50%;
      transform: translateX(-50%);
    }

    .node-port-top {
      top: -5px;
      left: 50%;
      transform: translateX(-50%);
    }
  }

  .flow-node-start {
    border-color: #67c23a;
    .node-icon { color: #67c23a; }
  }

  .flow-node-end {
    border-color: #909399;
    .node-icon { color: #909399; }
  }

  .flow-node-condition {
    border-color: #e6a23c;
    transform: rotate(45deg);
    .node-icon { color: #e6a23c; transform: rotate(-45deg); }
    .node-label { transform: rotate(-45deg); }
  }

  .flow-node-cc {
    border-color: #9c27b0;
    .node-icon { color: #9c27b0; }
  }

  .flow-edges {
    position: absolute;
    top: 0;
    left: 0;
    width: 100%;
    height: 100%;
    pointer-events: none;
    z-index: 1;
  }
}

.property-panel {
  width: 280px;
  background: #fff;
  border-left: 1px solid #ebeef5;
  padding: 16px;
  overflow-y: auto;

  .panel-title {
    font-size: 14px;
    font-weight: bold;
    color: #303133;
    margin-bottom: 12px;
    padding-bottom: 8px;
    border-bottom: 1px solid #ebeef5;
  }

  .property-form {
    .condition-tip {
      margin-top: 8px;
    }
  }
}

.designer-footer {
  display: flex;
  justify-content: space-between;
  align-items: center;
  padding: 12px 20px;
  background: #fff;
  border-top: 1px solid #ebeef5;

  .footer-actions {
    display: flex;
    gap: 12px;
  }
}

.json-preview {
  background: #2d3748;
  color: #e2e8f0;
  padding: 16px;
  border-radius: 4px;
  max-height: 400px;
  overflow: auto;
  font-size: 12px;
  line-height: 1.5;
}
</style>
