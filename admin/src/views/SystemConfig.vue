<template>
  <div>
    <div style="display: flex; align-items: center; justify-content: space-between; margin-bottom: 20px">
      <h2 style="margin: 0">系统配置</h2>
      <el-button type="primary" @click="handleAdd">新增配置</el-button>
    </div>

    <el-card>
      <el-tabs v-model="activeType" @tab-change="fetchConfigs">
        <el-tab-pane v-for="tab in configTypes" :key="tab.type" :label="tab.label" :name="tab.type" />
      </el-tabs>

      <el-table :data="configs" stripe v-loading="loading" style="width: 100%">
        <el-table-column prop="configName" label="配置名称" min-width="140" />
        <el-table-column label="状态" width="100">
          <template #default="{ row }">
            <el-tag :type="row.enabled ? 'success' : 'info'">{{ row.enabled ? '已启用' : '未启用' }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column label="配置内容" min-width="300">
          <template #default="{ row }">
            <div style="font-size: 13px; color: #666; white-space: pre-wrap; font-family: monospace">{{ formatContent(row.configContent) }}</div>
          </template>
        </el-table-column>
        <el-table-column label="更新时间" width="170">
          <template #default="{ row }">{{ row.updatedAt?.replace('T', ' ') }}</template>
        </el-table-column>
        <el-table-column label="操作" width="220" fixed="right">
          <template #default="{ row }">
            <el-button size="small" @click="handleEdit(row)">编辑</el-button>
            <el-button
              size="small"
              :type="row.enabled ? 'warning' : 'success'"
              :loading="enablingId === row.id"
              @click="handleEnable(row)"
            >{{ row.enabled ? '禁用' : '启用' }}</el-button>
            <el-popconfirm title="确认删除？" @confirm="handleDelete(row.id)">
              <template #reference>
                <el-button size="small" type="danger">删除</el-button>
              </template>
            </el-popconfirm>
          </template>
        </el-table-column>
      </el-table>
    </el-card>

    <!-- 新增/编辑 Dialog -->
    <el-dialog
      v-model="dialogVisible"
      :title="isEdit ? '编辑配置' : '新增配置'"
      width="560px"
      :close-on-click-modal="false"
    >
      <el-form ref="formRef" :model="form" :rules="formRules" label-width="120px">
        <el-form-item label="配置名称" prop="configName">
          <el-input v-model="form.configName" placeholder="例如：生产环境 MinIO" />
        </el-form-item>
        <el-form-item label="启用">
          <el-switch v-model="form.enabled" />
        </el-form-item>
        <template v-for="field in currentFields" :key="field.key">
          <el-form-item v-if="field.type === 'switch'" :label="field.label">
            <el-switch
              :model-value="form.contentObj[field.key] === 'true' || form.contentObj[field.key] === true"
              @update:model-value="form.contentObj[field.key] = $event ? 'true' : 'false'"
            />
          </el-form-item>
          <el-form-item v-else :label="field.label" :prop="'contentObj.' + field.key" :rules="[{ required: field.required, message: `请输入${field.label}`, trigger: 'blur' }]">
            <el-input
              v-model="form.contentObj[field.key]"
              :placeholder="field.placeholder"
              :type="field.type || 'text'"
            />
          </el-form-item>
        </template>
      </el-form>
      <template #footer>
        <el-button @click="dialogVisible = false">取消</el-button>
        <el-button type="primary" :loading="saving" @click="handleSave">保存</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, reactive, computed, onMounted, watch } from 'vue'
import { getConfigs, createConfig, updateConfig, deleteConfig, enableConfig } from '../api'
import { ElMessage } from 'element-plus'

const configTypes = [
  { type: 'MINIO', label: 'MinIO 对象存储' },
  { type: 'SMS', label: '短信服务(Spug)' },
  { type: 'LOGIN_WHITELIST', label: '固定登录账号' },
  { type: 'AI_MODEL', label: 'AI 模型' }
]

const typeFieldMap = {
  MINIO: [
    { key: 'endpoint', label: 'Endpoint', placeholder: 'http://localhost:9000', required: true },
    { key: 'accessKey', label: 'Access Key', placeholder: 'minioadmin', required: true },
    { key: 'secretKey', label: 'Secret Key', placeholder: 'minioadmin', required: true },
    { key: 'bucket', label: 'Bucket', placeholder: 'labedit-images', required: true }
  ],
  SMS: [
    { key: 'url', label: '推送接口地址', placeholder: 'https://push.spug.cc/sms/xxx', required: true },
    { key: 'name', label: '短信标头', placeholder: '推送助手', required: true }
  ],
  LOGIN_WHITELIST: [
    { key: 'phone', label: '固定手机号', placeholder: '13800138000', required: true },
    { key: 'code', label: '固定验证码', placeholder: '123456', required: true }
  ],
  AI_MODEL: [
    { key: 'apiKey', label: 'API Key', placeholder: 'your-api-key', required: true },
    { key: 'apiUrl', label: 'API URL', placeholder: 'https://api.openai.com/v1/chat/completions', required: true },
    { key: 'model', label: '模型名', placeholder: 'gpt-4o', required: false },
    { key: 'vision', label: '支持图片识别', type: 'switch', required: false }
  ]
}

const activeType = ref('MINIO')
const configs = ref([])
const loading = ref(false)
const dialogVisible = ref(false)
const isEdit = ref(false)
const editingId = ref(null)
const saving = ref(false)
const enablingId = ref(null)
const formRef = ref(null)

const currentFields = computed(() => typeFieldMap[activeType.value] || [])

const defaultContent = computed(() => {
  const obj = {}
  for (const f of currentFields.value) {
    obj[f.key] = f.type === 'switch' ? 'false' : ''
  }
  return obj
})

const form = reactive({
  configName: '',
  enabled: false,
  contentObj: {}
})

const formRules = {
  configName: [{ required: true, message: '请输入配置名称', trigger: 'blur' }]
}

function resetForm() {
  form.configName = ''
  form.enabled = false
  form.contentObj = { ...defaultContent.value }
  editingId.value = null
  isEdit.value = false
}

watch(activeType, () => {
  if (!isEdit.value) {
    form.contentObj = { ...defaultContent.value }
  }
})

onMounted(() => {
  fetchConfigs()
})

async function fetchConfigs() {
  loading.value = true
  try {
    const res = await getConfigs(activeType.value)
    configs.value = res.data || []
  } catch {
    // handled by interceptor
  } finally {
    loading.value = false
  }
}

function handleAdd() {
  resetForm()
  dialogVisible.value = true
}

function handleEdit(row) {
  isEdit.value = true
  editingId.value = row.id
  form.configName = row.configName
  form.enabled = row.enabled
  try {
    form.contentObj = JSON.parse(row.configContent)
  } catch {
    form.contentObj = {}
  }
  dialogVisible.value = true
}

async function handleSave() {
  const valid = await formRef.value.validate().catch(() => false)
  if (!valid) return

  saving.value = true
  try {
    const payload = {
      type: activeType.value,
      configName: form.configName,
      enabled: form.enabled,
      configContent: JSON.stringify(form.contentObj)
    }

    if (isEdit.value) {
      await updateConfig(editingId.value, payload)
      ElMessage.success('更新成功')
    } else {
      await createConfig(payload)
      ElMessage.success('创建成功')
    }
    dialogVisible.value = false
    fetchConfigs()
  } catch {
    // handled by interceptor
  } finally {
    saving.value = false
  }
}

async function handleEnable(row) {
  enablingId.value = row.id
  try {
    if (row.enabled) {
      // 当前是启用状态 → 只是禁用这条（更新时设 enabled=false）
      await updateConfig(row.id, {
        type: row.type,
        configName: row.configName,
        enabled: false,
        configContent: row.configContent
      })
      ElMessage.success('已禁用')
    } else {
      await enableConfig(row.id)
      ElMessage.success('已启用')
    }
    fetchConfigs()
  } catch {
    // handled by interceptor
  } finally {
    enablingId.value = null
  }
}

async function handleDelete(id) {
  try {
    await deleteConfig(id)
    ElMessage.success('删除成功')
    fetchConfigs()
  } catch {
    // handled by interceptor
  }
}

function formatContent(json) {
  try {
    const obj = JSON.parse(json)
    return Object.entries(obj)
      .map(([k, v]) => `${k}: ${v}`)
      .join('\n')
  } catch {
    return json
  }
}
</script>
