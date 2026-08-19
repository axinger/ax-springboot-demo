<template>
  <div class="page-container">
    <div class="page-header">
      <h2>流程定义</h2>
      <p class="header-desc">管理已部署的流程定义</p>
    </div>

    <div class="page-content">
      <!-- 筛选条件 -->
      <div class="filter-section">
        <el-form :inline="true" :model="filterForm">
          <el-form-item label="流程名称">
            <el-input v-model="filterForm.name" placeholder="请输入流程名称" clearable />
          </el-form-item>
          <el-form-item label="分类">
            <el-select v-model="filterForm.category" placeholder="请选择" clearable>
              <el-option label="财务" value="finance" />
              <el-option label="人事" value="hr" />
              <el-option label="项目" value="project" />
              <el-option label="行政" value="admin" />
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

      <!-- 流程定义列表 -->
      <el-table
        :data="definitionList"
        v-loading="loading"
        stripe
        border
        style="width: 100%"
      >
        <el-table-column type="index" label="序号" width="60" align="center" />
        <el-table-column prop="key" label="流程KEY" width="180" show-overflow-tooltip />
        <el-table-column prop="name" label="流程名称" min-width="160" show-overflow-tooltip />
        <el-table-column prop="description" label="描述" min-width="200" show-overflow-tooltip />
        <el-table-column prop="category" label="分类" width="100" align="center">
          <template #default="{ row }">
            <el-tag size="small">{{ row.category || '未分类' }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="version" label="版本" width="70" align="center" />
        <el-table-column prop="active" label="状态" width="80" align="center">
          <template #default="{ row }">
            <el-tag v-if="row.active === 1" type="success" size="small">激活</el-tag>
            <el-tag v-else type="info" size="small">未激活</el-tag>
          </template>
        </el-table-column>
        <el-table-column label="操作" width="260" align="center" fixed="right">
          <template #default="{ row }">
            <el-button type="primary" size="small" @click="startProcess(row)">发起</el-button>
            <el-button size="small" @click="viewXml(row)">XML</el-button>
            <el-button
              v-if="row.active === 1"
              type="warning"
              size="small"
              @click="suspendDefinition(row)"
            >挂起</el-button>
            <el-button
              v-else
              type="success"
              size="small"
              @click="activateDefinition(row)"
            >激活</el-button>
          </template>
        </el-table-column>
      </el-table>
    </div>

    <!-- XML预览对话框 -->
    <el-dialog v-model="xmlDialogVisible" title="流程定义XML" width="70%">
      <pre class="xml-preview">{{ xmlContent }}</pre>
      <template #footer>
        <el-button @click="xmlDialogVisible = false">关闭</el-button>
        <el-button type="primary" @click="copyXml">复制</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, reactive, onMounted } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { workflowApi } from '@/api/workflow'

const router = useRouter()

const loading = ref(false)
const definitionList = ref([])
const xmlDialogVisible = ref(false)
const xmlContent = ref('')

const filterForm = reactive({
  name: '',
  category: '',
})

// 加载流程定义列表
const loadDefinitions = async () => {
  loading.value = true
  try {
    const res = await workflowApi.getProcessDefinitions(filterForm.category)
    definitionList.value = res.data || []
  } catch (error) {
    console.error('加载流程定义失败:', error)
  } finally {
    loading.value = false
  }
}

const handleSearch = () => {
  loadDefinitions()
}

const handleReset = () => {
  filterForm.name = ''
  filterForm.category = ''
  loadDefinitions()
}

// 发起流程
const startProcess = (row) => {
  router.push({
    path: '/process/start',
    query: { key: row.key, name: row.name },
  })
}

// 查看XML
const viewXml = async (row) => {
  try {
    const res = await workflowApi.getProcessDefinitionXml(row.id)
    xmlContent.value = res.data || ''
    xmlDialogVisible.value = true
  } catch (error) {
    ElMessage.error('加载XML失败')
  }
}

// 复制XML
const copyXml = () => {
  navigator.clipboard.writeText(xmlContent.value).then(() => {
    ElMessage.success('已复制到剪贴板')
  })
}

// 挂起流程定义
const suspendDefinition = async (row) => {
  try {
    await workflowApi.suspendProcessDefinition(row.id)
    ElMessage.success('已挂起')
    loadDefinitions()
  } catch (error) {
    ElMessage.error('挂起失败')
  }
}

// 激活流程定义
const activateDefinition = async (row) => {
  try {
    await workflowApi.activateProcessDefinition(row.id)
    ElMessage.success('已激活')
    loadDefinitions()
  } catch (error) {
    ElMessage.error('激活失败')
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

.xml-preview {
  background: #2d3748;
  color: #e2e8f0;
  padding: 16px;
  border-radius: 4px;
  max-height: 500px;
  overflow: auto;
  font-size: 12px;
  line-height: 1.5;
}
</style>
