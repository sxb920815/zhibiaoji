<template>
  <view class="page">
    <!-- 记录列表 -->
    <view v-if="records.length === 0" class="empty">
      <text class="empty-text">暂无记录</text>
    </view>

    <view v-for="rec in records" :key="rec.id" class="card-wrapper">
      <view class="card-inner"
        :style="{ transform: 'translateX(' + (swipedId === rec.id ? -120 : 0) + 'rpx)' }"
        @touchstart="onTouchStart($event, rec.id)"
        @touchmove="onTouchMove($event, rec.id)"
        @touchend="onTouchEnd"
      >
        <view class="record-card">
          <view class="record-time">{{ formatTime(rec.createdAt) }}</view>
          <view v-for="rv in rec.values" :key="rv.tagId" class="record-line">
            <text class="record-tag">{{ rv.tagName }}:</text>
            <text class="record-value">{{ rv.value }}</text>
          </view>
        </view>
        <view class="delete-btn" @click.stop="handleDelete(rec)">
          <text class="delete-text">删除</text>
        </view>
      </view>
    </view>

    <!-- 固定底部按钮 -->
    <view class="fixed-bottom">
      <button class="add-record-btn" @click="goAddRecord">+ 添加记录</button>
    </view>
  </view>
</template>

<script>
import { getProject, getRecords, deleteRecord } from '../../api'

const RECORDS_CACHE_PREFIX = 'cached_records_'

export default {
  data() {
    return {
      projectId: null,
      project: null,
      records: [],
      swipedId: null,
      touchStartX: 0,
      touchStartY: 0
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
    onTouchStart(e, id) {
      this.touchStartX = e.touches[0].clientX
      this.touchStartY = e.touches[0].clientY
    },
    onTouchMove(e, id) {
      const dx = e.touches[0].clientX - this.touchStartX
      const dy = e.touches[0].clientY - this.touchStartY
      if (Math.abs(dy) > Math.abs(dx)) return
      if (dx < -10) {
        this.swipedId = id
      } else if (dx > 10 && this.swipedId === id) {
        this.swipedId = null
      }
    },
    onTouchEnd() {},
    async handleDelete(rec) {
      this.swipedId = null
      const userId = uni.getStorageSync('userId')
      try {
        await deleteRecord(rec.id, userId)
        const cacheKey = RECORDS_CACHE_PREFIX + this.projectId
        uni.removeStorageSync(cacheKey)
        this.records = this.records.filter(r => r.id !== rec.id)
        uni.setStorageSync(cacheKey, { project: this.project, records: this.records })
        uni.showToast({ title: '已删除', icon: 'success' })
      } catch (e) {
        console.error(e)
      }
    },
    goAddRecord() {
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

.card-wrapper {
  overflow: hidden;
  margin-bottom: 16rpx;
  border-radius: 12rpx;
}
.card-inner {
  display: flex;
  transition: transform 0.2s;
}
.record-card {
  flex-shrink: 0;
  width: 100%;
  background: #fff;
  border-radius: 12rpx;
  padding: 24rpx;
  box-shadow: 0 2rpx 12rpx rgba(0,0,0,.06);
}
.delete-btn {
  flex-shrink: 0;
  width: 120rpx;
  background: #F56C6C;
  display: flex;
  align-items: center;
  justify-content: center;
  border-radius: 0 12rpx 12rpx 0;
}
.delete-text {
  color: #fff;
  font-size: 28rpx;
}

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
