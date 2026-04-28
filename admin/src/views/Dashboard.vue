<template>
  <div>
    <h2 style="margin-bottom: 20px">仪表盘</h2>
    <el-row :gutter="20">
      <el-col :span="6" v-for="item in cards" :key="item.label">
        <el-card shadow="hover">
          <div style="display: flex; align-items: center">
            <el-icon :size="40" :color="item.color">
              <component :is="item.icon" />
            </el-icon>
            <div style="margin-left: 16px">
              <div style="font-size: 28px; font-weight: bold">{{ item.value }}</div>
              <div style="color: #999; font-size: 14px">{{ item.label }}</div>
            </div>
          </div>
        </el-card>
      </el-col>
    </el-row>
  </div>
</template>

<script setup>
import { ref, onMounted } from 'vue'
import { User, Document, TrendCharts, CircleCheck } from '@element-plus/icons-vue'
import { getActivity } from '../api'

const cards = ref([
  { label: '总用户数', value: 0, icon: User, color: '#409EFF' },
  { label: '总记录数', value: 0, icon: Document, color: '#67C23A' },
  { label: '近7天活跃用户', value: 0, icon: TrendCharts, color: '#E6A23C' },
  { label: '近7天记录数', value: 0, icon: CircleCheck, color: '#F56C6C' }
])

onMounted(async () => {
  try {
    const res = await getActivity()
    const data = res.data
    cards.value[0].value = data.totalUsers ?? 0
    cards.value[1].value = data.totalRecords ?? 0
    cards.value[2].value = data.recentActiveUsers ?? 0
    cards.value[3].value = data.recent7dRecords ?? 0
  } catch {
    // handled by interceptor
  }
})
</script>
