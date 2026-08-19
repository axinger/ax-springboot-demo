<template>
  <div class="page-container">
    <div class="page-header">
      <el-page-header @back="$router.back()">
        <template #content>
          <span class="page-title">发起流程</span>
        </template>
      </el-page-header>
    </div>

    <div class="page-content">
      <!-- 选择流程 -->
      <el-card v-if="!selectedProcess" shadow="never" class="select-card">
        <template #header>
          <div class="card-header">
            <span>选择要发起的流程</span>
          </div>
        </template>
        <el-radio-group v-model="selectedKey" class="process-select-group">
          <el-radio
            v-for="def in definitionList"
            :key="def.key"
            :value="def.key"
            class="process-select-item"
            border
          >
            <div class="process-item-content">
              <div class="process-item-name">{{ def.name }}</div>
              <div class="process-item-desc">{{ def.description || '暂无描述' }}</div>
              <div class="process-item-meta">
                <el-tag size="small">KEY: {{ def.key }}</el-tag>
                <el-tag size="small" type="info">v{{ def.version }}</el-tag>
              </div>
            </div>
          </el-radio>
        </el-radio-group>
        <div class="select-actions">
          <el-button type="primary" :disabled="!selectedKey" @click="confirmSelect">下一步</el-button>
        </div>
      </el-card>

      <!-- 填写表单 -->
      <el-card v-else shadow="never" class="form-card">
        <template #header>
          <div class="card-header">
            <span>{{ selectedProcess.name }} - 填写表单</span>
          </div>
        </template>

        <el-form
          ref="formRef"
          :model="formData"
          :rules="formRules"
          label-width="120px"
          class="process-form"
        >
          <el-form-item label="业务标题" prop="businessTitle">
            <el-input v-model="formData.businessTitle" placeholder="请输入业务标题" maxlength="100" show-word-limit />
          </el-form-item>

          <!-- 费用报销表单 -->
          <template v-if="selectedProcess.key === 'expense_approval'">
            <el-form-item label="报销金额" prop="amount" required>
              <el-input-number v-model="formData.amount" :min="0" :precision="2" :step="100" style="width: 100%" />
              <div class="form-tip">金额 >= 5000 需要财务审批，>= 50000 需要总经理审批</div>
            </el-form-item>
            <el-form-item label="报销类型" prop="expenseType" required>
              <el-select v-model="formData.expenseType" placeholder="请选择报销类型" style="width: 100%">
                <el-option label="差旅费" value="travel" />
                <el-option label="招待费" value="entertainment" />
                <el-option label="办公费" value="office" />
                <el-option label="其他" value="other" />
              </el-select>
            </el-form-item>
            <el-form-item label="报销说明" prop="description" required>
              <el-input
                v-model="formData.description"
                type="textarea"
                :rows="4"
                placeholder="请详细说明报销事由"
                maxlength="500"
                show-word-limit
              />
            </el-form-item>
          </template>

          <!-- 请假表单 -->
          <template v-else-if="selectedProcess.key === 'leave_approval'">
            <el-form-item label="请假类型" prop="leaveType" required>
              <el-select v-model="formData.leaveType" placeholder="请选择请假类型" style="width: 100%">
                <el-option label="事假" value="personal" />
                <el-option label="病假" value="sick" />
                <el-option label="年假" value="annual" />
                <el-option label="调休" value="compensatory" />
              </el-select>
            </el-form-item>
            <el-form-item label="请假天数" prop="days" required>
              <el-input-number v-model="formData.days" :min="0.5" :step="0.5" :precision="1" style="width: 100%" />
            </el-form-item>
            <el-form-item label="开始时间" prop="startTime" required>
              <el-date-picker
                v-model="formData.startTime"
                type="datetime"
                placeholder="选择开始时间"
                value-format="YYYY-MM-DD HH:mm:ss"
                style="width: 100%"
              />
            </el-form-item>
            <el-form-item label="结束时间" prop="endTime" required>
              <el-date-picker
                v-model="formData.endTime"
                type="datetime"
                placeholder="选择结束时间"
                value-format="YYYY-MM-DD HH:mm:ss"
                style="width: 100%"
              />
            </el-form-item>
            <el-form-item label="请假事由" prop="reason" required>
              <el-input
                v-model="formData.reason"
                type="textarea"
                :rows="4"
                placeholder="请说明请假事由"
                maxlength="500"
                show-word-limit
              />
            </el-form-item>
          </template>

          <!-- 会签表单 -->
          <template v-else-if="selectedProcess.key === 'countersign_approval'">
            <el-form-item label="项目名称" prop="projectName" required>
              <el-input v-model="formData.projectName" placeholder="请输入项目名称" />
            </el-form-item>
            <el-form-item label="项目预算" prop="budget" required>
              <el-input-number v-model="formData.budget" :min="0" :step="10000" style="width: 100%" />
            </el-form-item>
            <el-form-item label="会签人员" prop="approverList" required>
              <el-select
                v-model="formData.approverList"
                multiple
                placeholder="请选择会签人员"
                style="width: 100%"
              >
                <el-option label="张三" value="zhangsan" />
                <el-option label="李四" value="lisi" />
                <el-option label="王五" value="wangwu" />
                <el-option label="赵六" value="zhaoliu" />
              </el-select>
              <div class="form-tip">会签需要所有审批人都同意才能通过</div>
            </el-form-item>
            <el-form-item label="项目说明" prop="description" required>
              <el-input
                v-model="formData.description"
                type="textarea"
                :rows="4"
                placeholder="请说明项目情况"
                maxlength="500"
                show-word-limit
              />
            </el-form-item>
          </template>

          <!-- 通用表单 -->
          <template v-else>
            <el-form-item label="业务说明" prop="description">
              <el-input
                v-model="formData.description"
                type="textarea"
                :rows="4"
                placeholder="请输入业务说明"
                maxlength="500"
                show-word-limit
              />
            </el-form-item>
          </template>

          <el-form-item>
            <el-button type="primary" @click="submitProcess" :loading="submitting">提交</el-button>
            <el-button @click="resetForm">重置</el-button>
            <el-button @click="goBack">返回</el-button>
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

const route = useRoute()
const router = useRouter()

const loading = ref(false)
const definitionList = ref([])
const selectedKey = ref(route.query.key || '')
const selectedProcess = ref(null)
const formRef = ref(null)
const submitting = ref(false)

const formData = reactive({
  businessTitle: '',
  amount: 0,
  expenseType: '',
  description: '',
  leaveType: '',
  days: 1,
  startTime: '',
  endTime: '',
  reason: '',
  projectName: '',
  budget: 0,
  approverList: [],
})

const formRules = {
  businessTitle: [{ required: true, message: '请输入业务标题', trigger: 'blur' }],
  amount: [{ required: true, message: '请输入报销金额', trigger: 'blur' }],
  expenseType: [{ required: true, message: '请选择报销类型', trigger: 'change' }],
  leaveType: [{ required: true, message: '请选择请假类型', trigger: 'change' }],
  days: [{ required: true, message: '请输入请假天数', trigger: 'blur' }],
  startTime: [{ required: true, message: '请选择开始时间', trigger: 'change' }],
  endTime: [{ required: true, message: '请选择结束时间', trigger: 'change' }],
  reason: [{ required: true, message: '请输入请假事由', trigger: 'blur' }],
  projectName: [{ required: true, message: '请输入项目名称', trigger: 'blur' }],
  budget: [{ required: true, message: '请输入项目预算', trigger: 'blur' }],
  approverList: [{ required: true, message: '请选择会签人员', trigger: 'change' }],
}

// 加载流程定义
const loadDefinitions = async () => {
  loading.value = true
  try {
    const res = await workflowApi.getProcessDefinitions()
    definitionList.value = res.data || []

    // 如果URL中带有key，自动选中
    if (route.query.key) {
      const found = definitionList.value.find(d => d.key === route.query.key)
      if (found) {
        selectedKey.value = found.key
      }
    }
  } catch (error) {
    console.error('加载流程定义失败:', error)
  } finally {
    loading.value = false
  }
}

// 确认选择
const confirmSelect = () => {
  selectedProcess.value = definitionList.value.find(d => d.key === selectedKey.value)
  // 设置默认业务标题
  if (selectedProcess.value) {
    formData.businessTitle = `${selectedProcess.value.name} - ${new Date().toLocaleDateString()}`
  }
}

// 提交流程
const submitProcess = async () => {
  const valid = await formRef.value?.validate().catch(() => false)
  if (!valid) return

  submitting.value = true
  try {
    const variables = { ...formData }
    delete variables.businessTitle

    const data = {
      processKey: selectedProcess.value.key,
      businessTitle: formData.businessTitle,
      formData: variables,
    }

    const res = await workflowApi.startProcess(data)
    ElMessage.success(`流程已发起！实例ID: ${res.data}`)
    router.push('/process/my')
  } catch (error) {
    console.error('发起流程失败:', error)
    ElMessage.error('发起流程失败: ' + (error.message || '未知错误'))
  } finally {
    submitting.value = false
  }
}

// 重置表单
const resetForm = () => {
  formRef.value?.resetFields()
}

// 返回
const goBack = () => {
  if (selectedProcess.value) {
    selectedProcess.value = null
    selectedKey.value = ''
  } else {
    router.back()
  }
}

onMounted(() => {
  loadDefinitions()
})
</script>

<style lang="scss" scoped>
.page-container {
  padding: 20px;
}

.page-header {
  margin-bottom: 16px;
}

.page-content {
  background: #fff;
  border-radius: 4px;
  padding: 20px;
  box-shadow: 0 1px 4px rgba(0, 0, 0, 0.04);
}

.select-card {
  .process-select-group {
    display: flex;
    flex-direction: column;
    gap: 12px;
  }

  .process-select-item {
    width: 100%;
    margin: 0 !important;
    padding: 16px !important;

    .process-item-content {
      .process-item-name {
        font-size: 16px;
        font-weight: bold;
        color: #303133;
        margin-bottom: 8px;
      }

      .process-item-desc {
        font-size: 13px;
        color: #909399;
        margin-bottom: 8px;
      }

      .process-item-meta {
        display: flex;
        gap: 8px;
      }
    }
  }

  .select-actions {
    margin-top: 20px;
    text-align: center;
  }
}

.form-card {
  .process-form {
    max-width: 600px;
  }

  .form-tip {
    font-size: 12px;
    color: #909399;
    margin-top: 4px;
  }
}
</style>
