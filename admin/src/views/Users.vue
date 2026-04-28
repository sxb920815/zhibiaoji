<template>
  <div>
    <h2 style="margin-bottom: 20px">用户管理</h2>
    <el-card>
      <el-table :data="users" stripe v-loading="loading" style="width: 100%">
        <el-table-column prop="id" label="ID" width="70" />
        <el-table-column label="昵称">
          <template #default="{ row }">
            <span>{{ row.nickname || '-' }}</span>
          </template>
        </el-table-column>
        <el-table-column prop="phone" label="手机号" width="140">
          <template #default="{ row }">{{ row.phone || '-' }}</template>
        </el-table-column>
        <el-table-column label="最后活跃" width="180">
          <template #default="{ row }">{{ formatTime(row.lastActiveTime) }}</template>
        </el-table-column>
        <el-table-column prop="recordCount" label="记录数" width="80" />
        <el-table-column label="注册时间" width="180">
          <template #default="{ row }">{{ formatTime(row.createdAt) }}</template>
        </el-table-column>
      </el-table>
    </el-card>
  </div>
</template>

<script setup>
import { ref, onMounted } from 'vue'
import { getUsers } from '../api'

const users = ref([])
const loading = ref(false)

function formatTime(t) {
  if (!t) return '-'
  return t.replace('T', ' ').substring(0, 19)
}

onMounted(async () => {
  loading.value = true
  try {
    const res = await getUsers()
    users.value = res.data || []
  } catch {
    // handled by interceptor
  } finally {
    loading.value = false
  }
})
</script>
