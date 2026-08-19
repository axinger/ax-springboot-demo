<template>
  <div class="page-container">
    <div class="page-header">
      <h2>已办任务</h2>
      <p class="header-desc">查看您已处理的任务记录</p>
    </div>

    <div class="page-content">
      <!-- 筛选条件 -->
      <div class="filter-section">
        <el-form :inline="true" :model="filterForm">
          <el-form-item label="流程名称">
            <el-input v-model="filterForm.processName" placeholder="请输入流程名称" clearable />
          </el-form-item>
          <el-form-item label="审批动作">
            <el-select v-model="filterForm.action" placeholder="请选择" clearable>
              <el-option label="同意" value="APPROVE" />
              <el-option label="拒绝" value="REJECT" />
              <el-option label="转办" value="TRANSFER" />
              <el-option label="加签" value="ADD_SIGN" />
            </el-select>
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
        <el-table-column prop="assigneeName" label="处理人" width="100" align="center" />
        <el-table-column prop="createTime" label="处理时间" width="160" align="center">
          <template #default="{ row }">
            {{ formatTime(row.createTime) }}
          </template>
        </el-table-column>
        <el-table-column label="审批动作" width="100" align="center">
          <template #default="{ row }">
            <el-tag v-if="row.action === 'APPROVE'" type="success" size="small">同意</el-tag>
            <el-tag v-else-if="row.action === 'REJECT'" type="danger" size="small">拒绝</el-tag>
            <el-tag v-else-if="row.action === 'TRANSFER'" type="warning" size="small">转办</el-tag>
            <el-tag v-else-if="row.action === 'ADD_SIGN'" type="primary" size="small">加签</el-tag>
            <el-tag v-else type="info" size="small">{{ row.action }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="comment" label="审批意见" min-width="200" show-overflow-tooltip />
        <el-table-column label="操作" width="120" align="center" fixed="right">
          <template #default="{ row }">
            <el-button size="small" @click="viewProcessDetail(row)">查看流程</el-button>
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
  </div>
</template>

<script setup>
import { ref, reactive, onMounted } from 'vue'
import { useRouter } from 'vue-router'
import { workflowApi } from '@/api/workflow'
import dayjs from 'dayjs'

const router = useRouter()

const loading = ref(false)
const taskList = ref([])

const filterForm = reactive({
  processName: '',
  action: '',
})

const pagination = reactive({
  page: 1,
  size: 10,
  total: 0,
})

// 加载已办任务
const loadTasks = async () => {
  loading.value = true
  try {
    const params = {
      page: pagination.page,
      size: pagination.size,
    }
    const res = await workflowApi.getDoneTasks(params)
    taskList.value = res.data || []
    pagination.total = res.data?.length || 0
  } catch (error) {
    console.error('加载已办任务失败:', error)
  } finally {
    loading.value = false
  }
}

const handleSearch = () => {
  pagination.page = 1
  loadTasks()
}

const handleReset = () => {
  filterForm.processName = ''
  filterForm.action = ''
  pagination.page = 1
  loadTasks()
}

const handlePageChange = (page) => {
  pagination.page = page
  loadTasks()
}

const handleSizeChange = (size) => {
  pagination.size = size
  pagination.page = 1
  loadTasks()
}

const viewProcessDetail = (row) => {
  router.push(`/process/detail/${row.processInstanceId}`)
}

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
</style>
