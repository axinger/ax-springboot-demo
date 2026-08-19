<template>
  <div class="page-container">
    <div class="page-header">
      <h2>流程监控</h2>
      <p class="header-desc">查看系统流程运行状态和统计数据</p>
    </div>

    <!-- 统计概览 -->
    <el-row :gutter="20" class="statistics-row">
      <el-col :xs="24" :sm="12" :md="6">
        <div class="stat-card stat-card-blue">
          <div class="stat-icon"><el-icon :size="36"><Loading /></el-icon></div>
          <div class="stat-info">
            <div class="stat-value">{{ stats.runningCount }}</div>
            <div class="stat-label">运行中实例</div>
          </div>
        </div>
      </el-col>
      <el-col :xs="24" :sm="12" :md="6">
        <div class="stat-card stat-card-green">
          <div class="stat-icon"><el-icon :size="36"><CircleCheck /></el-icon></div>
          <div class="stat-info">
            <div class="stat-value">{{ stats.completedCount }}</div>
            <div class="stat-label">已完成实例</div>
          </div>
        </div>
      </el-col>
      <el-col :xs="24" :sm="12" :md="6">
        <div class="stat-card stat-card-orange">
          <div class="stat-icon"><el-icon :size="36"><Bell /></el-icon></div>
          <div class="stat-info">
            <div class="stat-value">{{ stats.pendingCount }}</div>
            <div class="stat-label">待处理任务</div>
          </div>
        </div>
      </el-col>
      <el-col :xs="24" :sm="12" :md="6">
        <div class="stat-card stat-card-purple">
          <div class="stat-icon"><el-icon :size="36"><Files /></el-icon></div>
          <div class="stat-info">
            <div class="stat-value">{{ stats.definitionCount }}</div>
            <div class="stat-label">流程定义</div>
          </div>
        </div>
      </el-col>
    </el-row>

    <el-row :gutter="20">
      <!-- 流程定义统计 -->
      <el-col :xs="24" :md="12">
        <el-card shadow="never" class="chart-card">
          <template #header>
            <div class="card-header">
              <span>流程定义统计</span>
            </div>
          </template>
          <el-table :data="definitionList" stripe size="small">
            <el-table-column prop="name" label="流程名称" show-overflow-tooltip />
            <el-table-column prop="key" label="KEY" width="140" />
            <el-table-column prop="version" label="版本" width="60" align="center" />
            <el-table-column label="状态" width="80" align="center">
              <template #default="{ row }">
                <el-tag v-if="row.active === 1" type="success" size="small">激活</el-tag>
                <el-tag v-else type="info" size="small">挂起</el-tag>
              </template>
            </el-table-column>
          </el-table>
        </el-card>
      </el-col>

      <!-- 运行中的流程 -->
      <el-col :xs="24" :md="12">
        <el-card shadow="never" class="chart-card">
          <template #header>
            <div class="card-header">
              <span>运行中的流程</span>
            </div>
          </template>
          <el-table :data="runningProcesses" stripe size="small">
            <el-table-column prop="businessTitle" label="业务标题" show-overflow-tooltip />
            <el-table-column prop="processDefinitionName" label="流程" width="120" />
            <el-table-column prop="initiatorName" label="发起人" width="80" align="center" />
            <el-table-column label="操作" width="80" align="center">
              <template #default="{ row }">
                <el-button size="small" @click="viewDetail(row)">查看</el-button>
              </template>
            </el-table-column>
          </el-table>
          <el-empty v-if="runningProcesses.length === 0" description="暂无运行中的流程" :image-size="60" />
        </el-card>
      </el-col>
    </el-row>

    <!-- 最近完成的流程 -->
    <el-card shadow="never" class="recent-card">
      <template #header>
        <div class="card-header">
          <span>最近完成的流程</span>
        </div>
      </template>
      <el-table :data="recentCompleted" stripe size="small">
        <el-table-column prop="businessTitle" label="业务标题" show-overflow-tooltip />
        <el-table-column prop="processDefinitionName" label="流程名称" width="160" />
        <el-table-column prop="initiatorName" label="发起人" width="100" align="center" />
        <el-table-column label="状态" width="100" align="center">
          <template #default>
            <el-tag type="success" size="small">已完成</el-tag>
          </template>
        </el-table-column>
        <el-table-column label="操作" width="100" align="center">
          <template #default="{ row }">
            <el-button size="small" @click="viewDetail(row)">查看</el-button>
          </template>
        </el-table-column>
      </el-table>
      <el-empty v-if="recentCompleted.length === 0" description="暂无已完成的流程" :image-size="60" />
    </el-card>
  </div>
</template>

<script setup>
import { ref, reactive, onMounted } from 'vue'
import { useRouter } from 'vue-router'
import { workflowApi } from '@/api/workflow'

const router = useRouter()

const stats = reactive({
  runningCount: 0,
  completedCount: 0,
  pendingCount: 0,
  definitionCount: 0,
})

const definitionList = ref([])
const runningProcesses = ref([])
const recentCompleted = ref([])

// 加载统计数据
const loadStatistics = async () => {
  try {
    // 加载流程定义
    const defRes = await workflowApi.getProcessDefinitions()
    definitionList.value = defRes.data || []
    stats.definitionCount = definitionList.value.length

    // 加载我的流程（包含运行中和已完成的）
    const myRes = await workflowApi.getMyProcessInstances({ page: 1, size: 50 })
    const allProcesses = myRes.data || []
    runningProcesses.value = allProcesses.filter(p => p.status === 'RUNNING')
    recentCompleted.value = allProcesses.filter(p => p.status === 'COMPLETED').slice(0, 10)

    stats.runningCount = runningProcesses.value.length
    stats.completedCount = allProcesses.filter(p => p.status === 'COMPLETED').length

    // 加载待办任务
    const todoRes = await workflowApi.getTodoTasks({ page: 1, size: 1 })
    stats.pendingCount = todoRes.data?.length || 0
  } catch (error) {
    console.error('加载统计数据失败:', error)
  }
}

const viewDetail = (row) => {
  router.push(`/process/detail/${row.id}`)
}

onMounted(() => {
  loadStatistics()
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

.statistics-row {
  margin-bottom: 20px;
}

.stat-card {
  display: flex;
  align-items: center;
  padding: 20px;
  border-radius: 8px;
  cursor: default;
  color: #fff;

  .stat-icon {
    margin-right: 16px;
    opacity: 0.8;
  }

  .stat-info {
    .stat-value {
      font-size: 28px;
      font-weight: bold;
    }

    .stat-label {
      font-size: 14px;
      opacity: 0.8;
      margin-top: 4px;
    }
  }
}

.stat-card-blue {
  background: linear-gradient(135deg, #409eff 0%, #66b1ff 100%);
}

.stat-card-green {
  background: linear-gradient(135deg, #67c23a 0%, #85ce61 100%);
}

.stat-card-orange {
  background: linear-gradient(135deg, #e6a23c 0%, #ebb563 100%);
}

.stat-card-purple {
  background: linear-gradient(135deg, #9c27b0 0%, #ba68c8 100%);
}

.chart-card {
  margin-bottom: 20px;

  .card-header {
    font-size: 16px;
    font-weight: bold;
  }
}

.recent-card {
  .card-header {
    font-size: 16px;
    font-weight: bold;
  }
}
</style>
