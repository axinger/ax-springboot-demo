<template>
  <div class="page-container">
    <div class="page-header">
      <h2>我的流程</h2>
      <p class="header-desc">查看我发起的流程实例</p>
    </div>

    <div class="page-content">
      <!-- 状态筛选 -->
      <div class="status-filter">
        <el-radio-group v-model="statusFilter" @change="handleStatusChange">
          <el-radio-button value="">全部</el-radio-button>
          <el-radio-button value="RUNNING">运行中</el-radio-button>
          <el-radio-button value="COMPLETED">已完成</el-radio-button>
          <el-radio-button value="REJECTED">已拒绝</el-radio-button>
          <el-radio-button value="CANCELED">已取消</el-radio-button>
        </el-radio-group>
      </div>

      <!-- 流程列表 -->
      <el-table
        :data="processList"
        v-loading="loading"
        stripe
        border
        style="width: 100%"
      >
        <el-table-column type="index" label="序号" width="60" align="center" />
        <el-table-column prop="businessTitle" label="业务标题" min-width="180" show-overflow-tooltip />
        <el-table-column prop="processDefinitionName" label="流程名称" width="160" show-overflow-tooltip />
        <el-table-column prop="businessKey" label="业务主键" width="180" show-overflow-tooltip />
        <el-table-column label="状态" width="100" align="center">
          <template #default="{ row }">
            <el-tag v-if="row.status === 'RUNNING'" type="primary" size="small">运行中</el-tag>
            <el-tag v-else-if="row.status === 'COMPLETED'" type="success" size="small">已完成</el-tag>
            <el-tag v-else-if="row.status === 'REJECTED'" type="danger" size="small">已拒绝</el-tag>
            <el-tag v-else-if="row.status === 'CANCELED'" type="info" size="small">已取消</el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="startTime" label="发起时间" width="160" align="center">
          <template #default="{ row }">
            {{ formatTime(row.startTime) }}
          </template>
        </el-table-column>
        <el-table-column prop="currentNodeName" label="当前节点" width="140" align="center" />
        <el-table-column label="操作" width="200" align="center" fixed="right">
          <template #default="{ row }">
            <el-button size="small" @click="viewDetail(row)">详情</el-button>
            <el-button
              v-if="row.status === 'RUNNING'"
              type="danger"
              size="small"
              @click="cancelProcess(row)"
            >取消</el-button>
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
import { ElMessage, ElMessageBox } from 'element-plus'
import { workflowApi } from '@/api/workflow'
import dayjs from 'dayjs'

const router = useRouter()

const loading = ref(false)
const processList = ref([])
const statusFilter = ref('')

const pagination = reactive({
  page: 1,
  size: 10,
  total: 0,
})

// 加载流程列表
const loadProcesses = async () => {
  loading.value = true
  try {
    const params = {
      page: pagination.page,
      size: pagination.size,
      status: statusFilter.value || undefined,
    }
    const res = await workflowApi.getMyProcessInstances(params)
    processList.value = res.data || []
    pagination.total = res.data?.length || 0
  } catch (error) {
    console.error('加载流程列表失败:', error)
  } finally {
    loading.value = false
  }
}

const handleStatusChange = () => {
  pagination.page = 1
  loadProcesses()
}

const handlePageChange = (page) => {
  pagination.page = page
  loadProcesses()
}

const handleSizeChange = (size) => {
  pagination.size = size
  pagination.page = 1
  loadProcesses()
}

const viewDetail = (row) => {
  router.push(`/process/detail/${row.id}`)
}

// 取消流程
const cancelProcess = async (row) => {
  try {
    await ElMessageBox.confirm('确定要取消此流程吗？', '提示', {
      type: 'warning',
    })
    await workflowApi.deleteProcessInstance(row.id, '用户取消')
    ElMessage.success('流程已取消')
    loadProcesses()
  } catch (error) {
    if (error !== 'cancel') {
      console.error('取消流程失败:', error)
    }
  }
}

const formatTime = (time) => {
  if (!time) return '-'
  return dayjs(time).format('YYYY-MM-DD HH:mm:ss')
}

onMounted(() => {
  loadProcesses()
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

.status-filter {
  margin-bottom: 16px;
}

.pagination-wrapper {
  display: flex;
  justify-content: flex-end;
  margin-top: 16px;
}
</style>
