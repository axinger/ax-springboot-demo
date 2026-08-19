<template>
  <div class="page-container">
    <div class="page-header">
      <el-page-header @back="$router.back()">
        <template #content>
          <span class="page-title">流程详情</span>
        </template>
      </el-page-header>
    </div>

    <div v-loading="loading" class="detail-container">
      <!-- 流程基本信息 -->
      <el-card class="detail-card" shadow="never">
        <template #header>
          <div class="card-header">
            <span>流程信息</span>
            <el-tag :type="getStatusType(processDetail.status)" size="small">
              {{ getStatusLabel(processDetail.status) }}
            </el-tag>
          </div>
        </template>
        <el-descriptions :column="3" border>
          <el-descriptions-item label="流程名称">{{ processDetail.processDefinitionName }}</el-descriptions-item>
          <el-descriptions-item label="业务标题">{{ processDetail.businessTitle }}</el-descriptions-item>
          <el-descriptions-item label="业务主键">{{ processDetail.businessKey }}</el-descriptions-item>
          <el-descriptions-item label="发起人">{{ processDetail.initiatorName }}</el-descriptions-item>
          <el-descriptions-item label="流程实例ID">{{ processDetail.id }}</el-descriptions-item>
          <el-descriptions-item label="开始时间">{{ formatTime(processDetail.startTime) }}</el-descriptions-item>
        </el-descriptions>
      </el-card>

      <!-- 流程图 -->
      <el-card class="detail-card" shadow="never">
        <template #header>
          <div class="card-header">
            <span>流程图</span>
          </div>
        </template>
        <div class="diagram-container">
          <img v-if="diagramUrl" :src="diagramUrl" alt="流程图" class="diagram-image" />
          <el-empty v-else description="暂无流程图" />
        </div>
      </el-card>

      <!-- 审批进度 -->
      <el-card class="detail-card" shadow="never">
        <template #header>
          <div class="card-header">
            <span>审批进度</span>
          </div>
        </template>
        <div class="approval-timeline">
          <el-timeline>
            <el-timeline-item
              v-for="(record, index) in approvalProgress"
              :key="index"
              :type="getTimelineItemType(record.nodeStatus, record.action)"
              :timestamp="formatTime(record.approvalTime)"
              placement="top"
            >
              <div class="timeline-content">
                <div class="timeline-header">
                  <strong>{{ record.taskName }}</strong>
                  <el-tag v-if="record.nodeStatus === 'CURRENT'" type="primary" size="small">当前节点</el-tag>
                  <el-tag v-else-if="record.action === 'APPROVE'" type="success" size="small">同意</el-tag>
                  <el-tag v-else-if="record.action === 'REJECT'" type="danger" size="small">拒绝</el-tag>
                  <el-tag v-else type="info" size="small">{{ record.action }}</el-tag>
                </div>
                <div class="timeline-body">
                  <span v-if="record.approverName" class="approver">处理人: {{ record.approverName }}</span>
                  <p v-if="record.comment" class="comment">{{ record.comment }}</p>
                </div>
              </div>
            </el-timeline-item>
          </el-timeline>
        </div>
      </el-card>
    </div>
  </div>
</template>

<script setup>
import { ref, onMounted } from 'vue'
import { useRoute } from 'vue-router'
import { workflowApi } from '@/api/workflow'
import dayjs from 'dayjs'

const route = useRoute()
const processInstanceId = route.params.processInstanceId

const loading = ref(false)
const processDetail = ref({})
const approvalProgress = ref([])
const diagramUrl = ref(null)

// 加载流程详情
const loadProcessDetail = async () => {
  loading.value = true
  try {
    const res = await workflowApi.getProcessInstance(processInstanceId)
    processDetail.value = res.data || {}

    // 加载审批进度
    await loadApprovalProgress(processInstanceId)
    // 加载流程图
    await loadDiagram(processInstanceId)
  } catch (error) {
    console.error('加载流程详情失败:', error)
  } finally {
    loading.value = false
  }
}

// 加载审批进度
const loadApprovalProgress = async (processInstanceId) => {
  try {
    const res = await workflowApi.getApprovalProgress(processInstanceId)
    approvalProgress.value = res.data || []
  } catch (error) {
    console.error('加载审批进度失败:', error)
  }
}

// 加载流程图
const loadDiagram = async (processInstanceId) => {
  try {
    const blob = await workflowApi.getProcessDiagram(processInstanceId)
    diagramUrl.value = URL.createObjectURL(blob)
  } catch (error) {
    console.error('加载流程图失败:', error)
  }
}

// 获取状态类型
const getStatusType = (status) => {
  const types = {
    RUNNING: 'primary',
    COMPLETED: 'success',
    REJECTED: 'danger',
    CANCELED: 'info',
  }
  return types[status] || 'info'
}

// 获取状态标签
const getStatusLabel = (status) => {
  const labels = {
    RUNNING: '运行中',
    COMPLETED: '已完成',
    REJECTED: '已拒绝',
    CANCELED: '已取消',
  }
  return labels[status] || status
}

// 获取时间线类型
const getTimelineItemType = (nodeStatus, action) => {
  if (nodeStatus === 'CURRENT') return 'primary'
  if (action === 'APPROVE') return 'success'
  if (action === 'REJECT') return 'danger'
  return 'info'
}

// 格式化时间
const formatTime = (time) => {
  if (!time) return '-'
  return dayjs(time).format('YYYY-MM-DD HH:mm:ss')
}

onMounted(() => {
  loadProcessDetail()
})
</script>

<style lang="scss" scoped>
.page-container {
  padding: 20px;
}

.page-header {
  margin-bottom: 16px;
}

.detail-container {
  .detail-card {
    margin-bottom: 16px;

    .card-header {
      display: flex;
      justify-content: space-between;
      align-items: center;
      font-size: 16px;
      font-weight: bold;
    }
  }

  .diagram-container {
    display: flex;
    justify-content: center;
    padding: 20px;

    .diagram-image {
      max-width: 100%;
      height: auto;
    }
  }

  .approval-timeline {
    padding: 16px;

    .timeline-content {
      .timeline-header {
        display: flex;
        align-items: center;
        gap: 12px;
        margin-bottom: 8px;
      }

      .timeline-body {
        .approver {
          font-size: 13px;
          color: #909399;
        }

        .comment {
          margin: 8px 0 0 0;
          padding: 8px;
          background: #f5f7fa;
          border-radius: 4px;
          font-size: 13px;
          color: #606266;
        }
      }
    }
  }
}
</style>
