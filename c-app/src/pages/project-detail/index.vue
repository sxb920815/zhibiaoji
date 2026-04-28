<template>
  <view class="page">
    <!-- 记录列表 -->
    <view v-if="records.length === 0" class="empty">
      <text class="empty-text">暂无记录</text>
    </view>

    <view v-for="rec in records" :key="rec.id" class="record-card">
      <view class="record-time">{{ formatTime(rec.createdAt) }}</view>
      <view v-for="rv in rec.values" :key="rv.tagId" class="record-line">
        <text class="record-tag">{{ rv.tagName }}:</text>
        <text class="record-value">{{ rv.value }}</text>
      </view>
    </view>

    <!-- 固定底部按钮 -->
    <view class="fixed-bottom">
      <button class="add-record-btn" @click="goAddRecord">+ 添加记录</button>
    </view>
  </view>
</template>

<script>
import { getProject, getRecords } from '../../api'

const RECORDS_CACHE_PREFIX = 'cached_records_'

export default {
  data() {
    return {
      projectId: null,
      project: null,
      records: []
    }
  },
  onLoad(options) {
    this.projectId = parseInt(options.id)
    const cacheKey = RECORDS_CACHE_PREFIX + this.projectId
    const cached = uni.getStorageSync(cacheKey)
    if (cached) {
      this.records = cached.records
      this.project = cached.project
      if (this.project) {
        uni.setNavigationBarTitle({ title: this.project.name })
      }
      return
    }
    this.loadData()
  },
  onPullDownRefresh() {
    this.loadData(true).then(() => uni.stopPullDownRefresh())
  },
  methods: {
    async loadData(forceRefresh) {
      const cacheKey = RECORDS_CACHE_PREFIX + this.projectId
      if (!forceRefresh && uni.getStorageSync(cacheKey)) return
      uni.showLoading({ title: '加载中...' })
      try {
        const [projRes, recRes] = await Promise.all([
          getProject(this.projectId),
          getRecords(this.projectId)
        ])
        this.project = projRes.data
        this.records = recRes.data || []
        uni.setStorageSync(cacheKey, { project: this.project, records: this.records })
        if (this.project) {
          uni.setNavigationBarTitle({ title: this.project.name })
        }
      } catch (e) {
        console.error(e)
      } finally {
        uni.hideLoading()
      }
    },
    goAddRecord() {
      // 通过 storage 传递指标集ID给 record tab
      uni.setStorageSync('selectedProjectId', this.projectId)
      uni.switchTab({ url: '/pages/tabs/record/index' })
    },
    formatTime(t) {
      if (!t) return ''
      return t.replace('T', ' ').substring(0, 19)
    }
  }
}
</script>

<style scoped>
.page { padding: 20rpx 30rpx; padding-bottom: 120rpx; }
.fixed-bottom {
  position: fixed;
  bottom: 0;
  left: 0;
  right: 0;
  padding: 16rpx 30rpx;
  padding-bottom: calc(16rpx + env(safe-area-inset-bottom));
  background: #fff;
  box-shadow: 0 -2rpx 12rpx rgba(0,0,0,.06);
}
.add-record-btn {
  width: 100%;
  height: 80rpx;
  line-height: 80rpx;
  background: #409EFF;
  color: #fff;
  border-radius: 12rpx;
  font-size: 30rpx;
  border: none;
}
.empty {
  display: flex;
  justify-content: center;
  margin-top: 200rpx;
}
.empty-text { color: #999; font-size: 28rpx; }
.record-card {
  background: #fff;
  border-radius: 12rpx;
  padding: 24rpx;
  margin-bottom: 16rpx;
  box-shadow: 0 2rpx 12rpx rgba(0,0,0,.06);
}
.record-time {
  font-size: 24rpx;
  color: #999;
  margin-bottom: 12rpx;
}
.record-line {
  display: flex;
  align-items: flex-start;
  padding: 6rpx 0;
  border-bottom: 1rpx solid #f5f5f5;
}
.record-line:last-child { border-bottom: none; }
.record-tag {
  font-size: 28rpx;
  color: #409EFF;
  font-weight: bold;
  width: 160rpx;
  flex-shrink: 0;
}
.record-value {
  font-size: 28rpx;
  color: #333;
  flex: 1;
  word-break: break-all;
}
</style>
