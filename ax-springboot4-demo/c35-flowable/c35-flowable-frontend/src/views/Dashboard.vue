<template>
  <div class="page-container">
    <!-- 欢迎区域 -->
    <div class="welcome-section">
      <h2>欢迎回来，{{ userName }}！</h2>
      <p class="welcome-desc">这是您的工作台，可以快速访问常用功能和查看待办事项。</p>
    </div>

    <!-- 统计卡片 -->
    <el-row :gutter="20" class="statistics-row">
      <el-col :xs="24" :sm="12" :md="6">
        <div class="stat-card stat-card-blue" @click="$router.push('/task/todo')">
          <div class="stat-icon"><el-icon :size="40"><Bell /></el-icon></div>
          <div class="stat-info">
            <div class="stat-value">{{ statistics.todoCount }}</div>
            <div class="stat-label">待办任务</div>
          </div>
        </div>
      </el-col>
      <el-col :xs="24" :sm="12" :md="6">
        <div class="stat-card stat-card-green" @click="$router.push('/task/done')">
          <div class="stat-icon"><el-icon :size="40"><CircleCheck /></el-icon></div>
          <div class="stat-info">
            <div class="stat-value">{{ statistics.doneCount }}</div>
            <div class="stat-label">已办任务</div>
          </div>
        </div>
      </el-col>
      <el-col :xs="24" :sm="12" :md="6">
        <div class="stat-card stat-card-orange" @click="$router.push('/process/my')">
          <div class="stat-icon"><el-icon :size="40"><Document /></el-icon></div>
          <div class="stat-info">
            <div class="stat-value">{{ statistics.myProcessCount }}</div>
            <div class="stat-label">我的流程</div>
          </div>
        </div>
      </el-col>
      <el-col :xs="24" :sm="12" :md="6">
        <div class="stat-card stat-card-purple" @click="$router.push('/process/list')">
          <div class="stat-icon"><el-icon :size="40"><Files /></el-icon></div>
          <div class="stat-info">
            <div class="stat-value">{{ statistics.definitionCount }}</div>
            <div class="stat-label">流程定义</div>
          </div>
        </div>
      </el-col>
    </el-row>

    <!-- 快捷操作 -->
    <el-row :gutter="20" class="quick-actions-row">
      <el-col :xs="24" :md="12">
        <div class="quick-card">
          <div class="quick-card-header">
            <h3>快捷操作</h3>
          </div>
          <div class="quick-card-body">
            <el-row :gutter="16">
              <el-col :span="8">
                <div class="quick-item" @click="$router.push('/process/start')">
                  <el-icon :size="32" color="#409eff"><Plus /></el-icon>
                  <span>发起流程</span>
                </div>
              </el-col>
              <el-col :span="8">
                <div class="quick-item" @click="$router.push('/process/design')">
                  <el-icon :size="32" color="#67c23a"><Edit /></el-icon>
                  <span>流程设计</span>
                </div>
              </el-col>
              <el-col :span="8">
                <div class="quick-item" @click="$router.push('/task/todo')">
                  <el-icon :size="32" color="#e6a23c"><Bell /></el-icon>
                  <span>处理待办</span>
                </div>
              </el-col>
            </el-row>
          </div>
        </div>
      </el-col>

      <el-col :xs="24" :md="12">
        <div class="quick-card">
          <div class="quick-card-header">
            <h3>最近待办</h3>
            <el-button text @click="$router.push('/task/todo')">查看全部</el-button>
          </div>
          <div class="quick-card-body">
            <el-empty v-if="todoList.length === 0" description="暂无待办任务" :image-size="60" />
            <div v-else class="todo-list">
              <div
                v-for="task in todoList"
                :key="task.id"
                class="todo-item"
                @click="handleTodoClick(task)"
              >
                <div class="todo-item-left">
                  <el-icon class="todo-icon"><Document /></el-icon>
                  <div class="todo-info">
                    <div class="todo-title">{{ task.name }}</div>
                    <div class="todo-subtitle">{{ task.processDefinitionName }} - {{ task.initiatorName }}</div>
                  </div>
                </div>
                <div class="todo-item-right">
                  <el-tag size="small" type="warning">待处理</el-tag>
                  <div class="todo-time">{{ formatTime(task.createTime) }}</div>
                </div>
              </div>
            </div>
          </div>
        </div>
      </el-col>
    </el-row>
  </div>
</template>

<script setup>
import { ref, computed, onMounted } from 'vue'
import { useRouter } from 'vue-router'
import { useUserStore } from '@/stores/user'
import { workflowApi } from '@/api/workflow'
import dayjs from 'dayjs'

const router = useRouter()
const userStore = useUserStore()

const userName = computed(() => userStore.userName || '管理员')

const statistics = ref({
  todoCount: 0,
  doneCount: 0,
  myProcessCount: 0,
  definitionCount: 0,
})

const todoList = ref([])

// 加载统计数据
const loadStatistics = async () => {
  try {
    // 并行请求
    const [todoRes, doneRes, myRes, defRes] = await Promise.all([
      workflowApi.getTodoTasks({ page: 1, size: 1 }),
      workflowApi.getDoneTasks({ page: 1, size: 1 }),
      workflowApi.getMyProcessInstances({ page: 1, size: 1 }),
      workflowApi.getProcessDefinitions(),
    ])

    statistics.value.todoCount = todoRes.data?.length || 0
    statistics.value.doneCount = doneRes.data?.length || 0
    statistics.value.myProcessCount = myRes.data?.length || 0
    statistics.value.definitionCount = defRes.data?.length || 0
  } catch (error) {
    console.error('加载统计数据失败:', error)
  }
}

// 加载最近待办
const loadRecentTodo = async () => {
  try {
    const res = await workflowApi.getTodoTasks({ page: 1, size: 5 })
    todoList.value = res.data || []
  } catch (error) {
    console.error('加载待办任务失败:', error)
  }
}

// 点击待办任务
const handleTodoClick = (task) => {
  router.push(`/task/detail/${task.id}`)
}

// 格式化时间
const formatTime = (time) => {
  if (!time) return ''
  return dayjs(time).format('MM-DD HH:mm')
}

onMounted(() => {
  loadStatistics()
  loadRecentTodo()
})
</script>

<style lang="scss" scoped>
.page-container {
  padding: 20px;
}

.welcome-section {
  margin-bottom: 20px;

  h2 {
    margin: 0 0 8px 0;
    font-size: 24px;
    color: #303133;
  }

  .welcome-desc {
    margin: 0;
    color: #909399;
    font-size: 14px;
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
  cursor: pointer;
  transition: all 0.3s;
  color: #fff;

  &:hover {
    transform: translateY(-4px);
    box-shadow: 0 8px 24px rgba(0, 0, 0, 0.15);
  }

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

.quick-actions-row {
  .quick-card {
    background: #fff;
    border-radius: 8px;
    box-shadow: 0 1px 4px rgba(0, 0, 0, 0.04);

    .quick-card-header {
      display: flex;
      justify-content: space-between;
      align-items: center;
      padding: 16px 20px;
      border-bottom: 1px solid #ebeef5;

      h3 {
        margin: 0;
        font-size: 16px;
        color: #303133;
      }
    }

    .quick-card-body {
      padding: 20px;
    }
  }
}

.quick-item {
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  padding: 16px;
  cursor: pointer;
  border-radius: 8px;
  transition: all 0.2s;

  &:hover {
    background: #f5f7fa;
  }

  span {
    margin-top: 8px;
    font-size: 13px;
    color: #606266;
  }
}

.todo-list {
  .todo-item {
    display: flex;
    justify-content: space-between;
    align-items: center;
    padding: 12px 0;
    border-bottom: 1px solid #ebeef5;
    cursor: pointer;
    transition: background 0.2s;

    &:hover {
      background: #f5f7fa;
    }

    &:last-child {
      border-bottom: none;
    }

    .todo-item-left {
      display: flex;
      align-items: center;

      .todo-icon {
        font-size: 24px;
        color: #409eff;
        margin-right: 12px;
      }

      .todo-info {
        .todo-title {
          font-size: 14px;
          color: #303133;
          margin-bottom: 4px;
        }

        .todo-subtitle {
          font-size: 12px;
          color: #909399;
        }
      }
    }

    .todo-item-right {
      text-align: right;

      .todo-time {
        font-size: 12px;
        color: #c0c4cc;
        margin-top: 4px;
      }
    }
  }
}
</style>
