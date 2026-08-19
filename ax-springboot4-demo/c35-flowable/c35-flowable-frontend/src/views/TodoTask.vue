<template>
  <div class="page-container">
    <div class="page-header">
      <h2>待办任务</h2>
      <p class="header-desc">查看和处理需要您审批的任务</p>
    </div>

    <div class="page-content">
      <!-- 筛选条件 -->
      <div class="filter-section">
        <el-form :inline="true" :model="filterForm">
          <el-form-item label="流程名称">
            <el-input v-model="filterForm.processName" placeholder="请输入流程名称" clearable />
          </el-form-item>
          <el-form-item label="发起人">
            <el-input v-model="filterForm.initiatorName" placeholder="请输入发起人" clearable />
          </el-form-item>
          <el-form-item label="时间范围">
            <el-date-picker
              v-model="filterForm.dateRange"
              type="daterange"
              range-separator="至"
              start-placeholder="开始日期"
              end-placeholder="结束日期"
              value-format="YYYY-MM-DD"
            />
          </el-form-item>
          <el-form-item>
            <el-button type="primary" @click="handleSearch">
              <el-icon><Search /></el-icon>搜索
            </el-button>
            <el-button @click="handleReset">重置</el-button>
          </el-form-item>
        </el-form>
      </div>

      <!-- 任务列表 -->
      <el-table
        :data="taskList"
        v-loading="loading"
        stripe
        border
        style="width: 100%"
      >
        <el-table-column type="index" label="序号" width="60" align="center" />
        <el-table-column prop="name" label="任务名称" min-width="160" show-overflow-tooltip />
        <el-table-column prop="processDefinitionName" label="流程名称" width="140" show-overflow-tooltip />
        <el-table-column prop="businessTitle" label="业务标题" width="160" show-overflow-tooltip />
        <el-table-column prop="initiatorName" label="发起人" width="100" align="center" />
        <el-table-column prop="createTime" label="创建时间" width="160" align="center">
          <template #default="{ row }">
            {{ formatTime(row.createTime) }}
          </template>
        </el-table-column>
        <el-table-column prop="priority" label="优先级" width="80" align="center">
          <template #default="{ row }">
            <el-tag v-if="row.priority >= 80" type="danger" size="small">紧急</el-tag>
            <el-tag v-else-if="row.priority >= 50" type="warning" size="small">高</el-tag>
            <el-tag v-else type="info" size="small">普通</el-tag>
          </template>
        </el-table-column>
        <el-table-column label="操作" width="200" align="center" fixed="right">
          <template #default="{ row }">
            <el-button type="primary" size="small" @click="handleApprove(row)">审批</el-button>
            <el-button size="small" @click="viewDetail(row)">详情</el-button>
          </template>
        </el-table-column>
      </el-table>

      <!-- 分页 -->
      <div class="pagination-wrapper">
        <el-pagination
          v-model:current-page="pagination.page"
          v-model:page-size="pagination.size"
          :page-sizes="[10, 20, 50, 100]"
          :total="pagination.total"
          layout="total, sizes, prev, pager, next, jumper"
          @size-change="handleSizeChange"
          @current-change="handlePageChange"
        />
      </div>
    </div>

    <!-- 审批对话框 -->
    <el-dialog v-model="approveDialogVisible" :title="`审批 - ${currentTask?.name || ''}`" width="600px">
      <div v-if="currentTask" class="approve-dialog-content">
        <div class="task-info">
          <el-descriptions :column="2" border size="small">
            <el-descriptions-item label="流程名称">{{ currentTask.processDefinitionName }}</el-descriptions-item>
            <el-descriptions-item label="业务标题">{{ currentTask.businessTitle }}</el-descriptions-item>
            <el-descriptions-item label="发起人">{{ currentTask.initiatorName }}</el-descriptions-item>
            <el-descriptions-item label="创建时间">{{ formatTime(currentTask.createTime) }}</el-descriptions-item>
          </el-descriptions>
        </div>

        <el-form :model="approveForm" label-width="100px" style="margin-top: 20px">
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
        </el-form>
      </div>

      <template #footer>
        <el-button @click="approveDialogVisible = false">取消</el-button>
        <el-button type="primary" @click="submitApprove" :loading="submitting">提交</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, reactive, onMounted } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { workflowApi } from '@/api/workflow'
import dayjs from 'dayjs'

const router = useRouter()

const loading = ref(false)
const taskList = ref([])
const approveDialogVisible = ref(false)
const currentTask = ref(null)
const submitting = ref(false)

const filterForm = reactive({
  processName: '',
  initiatorName: '',
  dateRange: [],
})

const pagination = reactive({
  page: 1,
  size: 10,
  total: 0,
})

const approveForm = reactive({
  action: 'APPROVE',
  comment: '',
  transferTargetId: '',
  signUserId: '',
})

// 加载任务列表
const loadTasks = async () => {
  loading.value = true
  try {
    const params = {
      page: pagination.page,
      size: pagination.size,
    }
    const res = await workflowApi.getTodoTasks(params)
    taskList.value = res.data || []
    pagination.total = res.data?.length || 0
  } catch (error) {
    console.error('加载待办任务失败:', error)
  } finally {
    loading.value = false
  }
}

// 搜索
const handleSearch = () => {
  pagination.page = 1
  loadTasks()
}

// 重置
const handleReset = () => {
  filterForm.processName = ''
  filterForm.initiatorName = ''
  filterForm.dateRange = []
  pagination.page = 1
  loadTasks()
}

// 分页变化
const handlePageChange = (page) => {
  pagination.page = page
  loadTasks()
}

const handleSizeChange = (size) => {
  pagination.size = size
  pagination.page = 1
  loadTasks()
}

// 审批
const handleApprove = (task) => {
  currentTask.value = task
  approveForm.action = 'APPROVE'
  approveForm.comment = ''
  approveForm.transferTargetId = ''
  approveForm.signUserId = ''
  approveDialogVisible.value = true
}

// 查看详情
const viewDetail = (task) => {
  router.push(`/task/detail/${task.id}`)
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

    await workflowApi.completeTask(currentTask.value.id, data)
    ElMessage.success('审批成功')
    approveDialogVisible.value = false
    loadTasks()
  } catch (error) {
    console.error('审批失败:', error)
    ElMessage.error('审批失败: ' + (error.message || '未知错误'))
  } finally {
    submitting.value = false
  }
}

// 格式化时间
const formatTime = (time) => {
  if (!time) return '-'
  return dayjs(time).format('YYYY-MM-DD HH:mm:ss')
}

onMounted(() => {
  loadTasks()
})
</script>

<style lang="scss" scoped>
.page-container {
  padding: 20px;
}

.page-header {
  margin-bottom: 16px;

  h2 {
    margin: 0 0 4px 0;
    font-size: 20px;
    color: #303133;
  }

  .header-desc {
    margin: 0;
    font-size: 13px;
    color: #909399;
  }
}

.page-content {
  background: #fff;
  border-radius: 4px;
  padding: 20px;
  box-shadow: 0 1px 4px rgba(0, 0, 0, 0.04);
}

.filter-section {
  margin-bottom: 16px;
  padding-bottom: 16px;
  border-bottom: 1px solid #ebeef5;
}

.pagination-wrapper {
  display: flex;
  justify-content: flex-end;
  margin-top: 16px;
}

.approve-dialog-content {
  .task-info {
    padding: 12px;
    background: #f5f7fa;
    border-radius: 4px;
  }
}
</style>
