<template>
  <div class="page-container">
    <div class="page-header">
      <el-page-header @back="$router.back()">
        <template #content>
          <span class="page-title">任务详情</span>
        </template>
      </el-page-header>
    </div>

    <div v-loading="loading" class="detail-container">
      <!-- 任务基本信息 -->
      <el-card class="detail-card" shadow="never">
        <template #header>
          <div class="card-header">
            <span>基本信息</span>
          </div>
        </template>
        <el-descriptions :column="3" border>
          <el-descriptions-item label="任务名称">{{ taskDetail.name }}</el-descriptions-item>
          <el-descriptions-item label="流程名称">{{ taskDetail.processDefinitionName }}</el-descriptions-item>
          <el-descriptions-item label="业务标题">{{ taskDetail.businessTitle }}</el-descriptions-item>
          <el-descriptions-item label="发起人">{{ taskDetail.initiatorName }}</el-descriptions-item>
          <el-descriptions-item label="审批人">{{ taskDetail.assigneeName }}</el-descriptions-item>
          <el-descriptions-item label="创建时间">{{ formatTime(taskDetail.createTime) }}</el-descriptions-item>
          <el-descriptions-item label="优先级">
            <el-tag v-if="taskDetail.priority >= 80" type="danger" size="small">紧急</el-tag>
            <el-tag v-else-if="taskDetail.priority >= 50" type="warning" size="small">高</el-tag>
            <el-tag v-else type="info" size="small">普通</el-tag>
          </el-descriptions-item>
          <el-descriptions-item label="流程实例ID">{{ taskDetail.processInstanceId }}</el-descriptions-item>
          <el-descriptions-item label="任务ID">{{ taskDetail.id }}</el-descriptions-item>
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

      <!-- 审批历史 -->
      <el-card class="detail-card" shadow="never">
        <template #header>
          <div class="card-header">
            <span>审批历史</span>
          </div>
        </template>
        <div class="approval-timeline">
          <el-timeline>
            <el-timeline-item
              v-for="(record, index) in approvalHistory"
              :key="index"
              :type="getTimelineItemType(record.action)"
              :timestamp="formatTime(record.approvalTime)"
              placement="top"
            >
              <div class="timeline-content">
                <div class="timeline-header">
                  <strong>{{ record.taskName }}</strong>
                  <el-tag :type="getActionTagType(record.action)" size="small">
                    {{ getActionLabel(record.action) }}
                  </el-tag>
                </div>
                <div class="timeline-body">
                  <span class="approver">处理人: {{ record.approverName }}</span>
                  <p v-if="record.comment" class="comment">{{ record.comment }}</p>
                </div>
              </div>
            </el-timeline-item>
          </el-timeline>
        </div>
      </el-card>

      <!-- 审批操作 -->
      <el-card v-if="canApprove" class="detail-card" shadow="never">
        <template #header>
          <div class="card-header">
            <span>审批操作</span>
          </div>
        </template>
        <el-form :model="approveForm" label-width="100px">
          <el-form-item label="审批动作" required>
            <el-radio-group v-model="approveForm.action">
              <el-radio value="APPROVE">同意</el-radio>
              <el-radio value="REJECT">拒绝</el-radio>
              <el-radio value="TRANSFER">转办</el-radio>
              <el-radio value="ADD_SIGN">加签</el-radio>
            </el-radio-group>
          </el-form-item>

          <el-form-item label="转办人" v-if="approveForm.action === 'TRANSFER'">
            <el-input v-model="approveForm.transferTargetId" placeholder="请输入转办人ID" />
          </el-form-item>

          <el-form-item label="加签人" v-if="approveForm.action === 'ADD_SIGN'">
            <el-input v-model="approveForm.signUserId" placeholder="请输入加签人ID" />
          </el-form-item>

          <el-form-item label="审批意见" required>
            <el-input
              v-model="approveForm.comment"
              type="textarea"
              :rows="4"
              placeholder="请输入审批意见"
              maxlength="500"
              show-word-limit
            />
          </el-form-item>

          <el-form-item>
            <el-button type="primary" @click="submitApprove" :loading="submitting">提交审批</el-button>
            <el-button @click="$router.back()">返回</el-button>
          </el-form-item>
        </el-form>
      </el-card>
    </div>
  </div>
</template>

<script setup>
import { ref, reactive, computed, onMounted } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { workflowApi } from '@/api/workflow'
import { useUserStore } from '@/stores/user'
import dayjs from 'dayjs'

const route = useRoute()
const router = useRouter()
const userStore = useUserStore()

const taskId = route.params.taskId
const loading = ref(false)
const taskDetail = ref({})
const approvalHistory = ref([])
const diagramUrl = ref(null)
const submitting = ref(false)

const approveForm = reactive({
  action: 'APPROVE',
  comment: '',
  transferTargetId: '',
  signUserId: '',
})

// 是否可以审批（当前用户是审批人）
const canApprove = computed(() => {
  return taskDetail.value.assignee === userStore.userId
})

// 加载任务详情
const loadTaskDetail = async () => {
  loading.value = true
  try {
    const res = await workflowApi.getTaskDetail(taskId)
    taskDetail.value = res.data || {}

    // 加载审批历史
    if (taskDetail.value.processInstanceId) {
      await loadApprovalHistory(taskDetail.value.processInstanceId)
      await loadDiagram(taskDetail.value.processInstanceId)
    }
  } catch (error) {
    console.error('加载任务详情失败:', error)
  } finally {
    loading.value = false
  }
}

// 加载审批历史
const loadApprovalHistory = async (processInstanceId) => {
  try {
    const res = await workflowApi.getApprovalHistory(processInstanceId)
    approvalHistory.value = res.data || []
  } catch (error) {
    console.error('加载审批历史失败:', error)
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

// 提交审批
const submitApprove = async () => {
  if (!approveForm.comment) {
    ElMessage.warning('请输入审批意见')
    return
  }

  submitting.value = true
  try {
    const data = {
      approved: approveForm.action === 'APPROVE',
      comment: approveForm.comment,
      transferTargetId: approveForm.transferTargetId || undefined,
      signUserId: approveForm.signUserId || undefined,
    }

    await workflowApi.completeTask(taskId, data)
    ElMessage.success('审批成功')
    router.back()
  } catch (error) {
    console.error('审批失败:', error)
    ElMessage.error('审批失败: ' + (error.message || '未知错误'))
  } finally {
    submitting.value = false
  }
}

// 获取时间线类型
const getTimelineItemType = (action) => {
  const types = {
    APPROVE: 'success',
    REJECT: 'danger',
    TRANSFER: 'warning',
    ADD_SIGN: 'primary',
    CC: 'info',
  }
  return types[action] || 'info'
}

// 获取动作标签类型
const getActionTagType = (action) => {
  const types = {
    APPROVE: 'success',
    REJECT: 'danger',
    TRANSFER: 'warning',
    ADD_SIGN: 'primary',
    CC: 'info',
  }
  return types[action] || 'info'
}

// 获取动作标签
const getActionLabel = (action) => {
  const labels = {
    APPROVE: '同意',
    REJECT: '拒绝',
    TRANSFER: '转办',
    ADD_SIGN: '加签',
    CC: '抄送',
  }
  return labels[action] || action
}

// 格式化时间
const formatTime = (time) => {
  if (!time) return '-'
  return dayjs(time).format('YYYY-MM-DD HH:mm:ss')
}

onMounted(() => {
  loadTaskDetail()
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
