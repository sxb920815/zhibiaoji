<template>
  <view class="page">
    <view v-if="records.length === 0" class="empty">
      <text class="empty-text">暂无记录</text>
    </view>

    <view v-else>
      <!-- 表头 -->
      <view class="table-header">
        <text class="th th-date">日期</text>
        <text v-for="col in tagColumns" :key="'h'+col.tagId" class="th th-tag">{{ col.tagName }}</text>
      </view>

      <!-- 数据行（左滑删除） -->
      <view v-for="rec in records" :key="rec.id" class="card-wrap">
        <view class="card-inner"
          :style="{ transform: 'translateX(' + (swipedId === rec.id ? -120 : 0) + 'rpx)' }"
          @touchstart="onTouchStart($event, rec.id)"
          @touchmove="onTouchMove($event, rec.id)"
          @touchend="onTouchEnd"
        >
          <view class="card-body">
            <text class="td td-date">{{ formatDate(rec.createdAt) }}</text>
            <text v-for="col in tagColumns" :key="'d'+rec.id+'_'+col.tagId" class="td td-tag">
              {{ getValue(rec, col.tagId) }}
            </text>
          </view>
          <view class="del-btn" :style="{ visibility: swipedId === rec.id ? 'visible' : 'hidden' }" @click.stop="handleDelete(rec)">
            <text class="del-text">删除</text>
          </view>
        </view>
      </view>
    </view>

    <view class="fixed-bottom">
      <view class="bottom-buttons">
        <button class="import-btn" @click="goImport">📥 导入</button>
        <button class="add-record-btn" @click="goAddRecord">+ 添加记录</button>
      </view>
    </view>
  </view>
</template>

<script>
import { getProject, getRecords, deleteRecord } from '../../api'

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
  computed: {
    tagColumns() {
      if (this.project && this.project.tags && this.project.tags.length > 0) {
        return this.project.tags.map(t => ({ tagId: t.id, tagName: t.name }))
      }
      if (this.records.length > 0 && this.records[0].values) {
        return this.records[0].values.map(v => ({ tagId: v.tagId, tagName: v.tagName }))
      }
      return []
    }
  },
  onLoad(options) {
    this.projectId = parseInt(options.id)
    this.loadData()
  },
  onShow() {
    if (this.projectId) this.loadData(true)
  },
  onPullDownRefresh() {
    this.loadData(true).then(() => uni.stopPullDownRefresh())
  },
  methods: {
    async loadData(forceRefresh) {
      if (!this.projectId) return
      uni.showLoading({ title: '加载中...' })
      try {
        const [projRes, recRes] = await Promise.all([
          getProject(this.projectId),
          getRecords(this.projectId)
        ])
        this.project = projRes.data || null
        this.records = recRes.data || []
        if (this.project) uni.setNavigationBarTitle({ title: this.project.name })
      } catch (e) {
        console.error(e)
      } finally {
        uni.hideLoading()
      }
    },
    getValue(rec, tagId) {
      if (!rec.values) return ''
      const found = rec.values.find(v => v.tagId === tagId)
      return found ? found.value : ''
    },
    formatDate(t) {
      if (!t) return ''
      return t.substring(5, 10)
    },
    onTouchStart(e, id) {
      this.touchStartX = e.touches[0].clientX
      this.touchStartY = e.touches[0].clientY
    },
    onTouchMove(e, id) {
      const dx = e.touches[0].clientX - this.touchStartX
      const dy = e.touches[0].clientY - this.touchStartY
      if (Math.abs(dy) > Math.abs(dx)) return
      // 阻止页面滚动
      if (Math.abs(dx) > 5) e.preventDefault()
      this.swipedId = dx < -10 ? id : (dx > 10 && this.swipedId === id ? null : this.swipedId)
    },
    onTouchEnd() {},
    async handleDelete(rec) {
      this.swipedId = null
      const userId = uni.getStorageSync('userId')
      try {
        await deleteRecord(rec.id, userId)
        this.records = this.records.filter(r => r.id !== rec.id)
        uni.showToast({ title: '已删除', icon: 'success' })
      } catch (e) { console.error(e) }
    },
    goImport() {
      uni.navigateTo({
        url: '/pages/import/index?projectId=' + this.projectId + '&projectName=' + encodeURIComponent(this.project ? this.project.name : '')
      })
    },
    goAddRecord() {
      uni.setStorageSync('selectedProjectId', this.projectId)
      uni.switchTab({ url: '/pages/tabs/record/index' })
    }
  }
}
</script>

<style scoped>
.page { padding: 20rpx 30rpx; padding-bottom: 120rpx; }

/* 表头 */
.table-header {
  display: flex;
  background: #f5f7fa;
  font-weight: bold;
  border-radius: 12rpx 12rpx 0 0;
  padding: 20rpx 0;
}
.th { font-size: 28rpx; color: #666; text-align: center; flex-shrink: 0; }
.th-date { width: 150rpx; }
.th-tag { width: 180rpx; }

/* 卡片左滑 */
.card-wrap {
  overflow: hidden;
  width: 100%;
  margin-bottom: 2rpx;
}
.card-inner {
  display: flex;
  transition: transform 0.2s;
  background: #fff;
  border-bottom: 1rpx solid #f0f0f0;
}
.card-body {
  display: flex;
  flex: 1;
}
.td {
  padding: 18rpx 0;
  font-size: 28rpx;
  color: #333;
  display: flex;
  align-items: center;
  justify-content: center;
  flex-shrink: 0;
}
.td-date { width: 150rpx; }
.td-tag { width: 180rpx; }

/* 删除按钮 */
.del-btn {
  flex-shrink: 0;
  width: 120rpx;
  background: #F56C6C;
  display: flex;
  align-items: center;
  justify-content: center;
}
.del-text { color: #fff; font-size: 30rpx; }

.fixed-bottom {
  position: fixed;
  bottom: 0; left: 0; right: 0;
  padding: 16rpx 30rpx;
  padding-bottom: calc(16rpx + env(safe-area-inset-bottom));
  background: #fff;
  box-shadow: 0 -2rpx 12rpx rgba(0,0,0,.06);
}
.bottom-buttons { display: flex; gap: 16rpx; }
.import-btn {
  flex-shrink: 0;
  width: 180rpx; height: 80rpx; line-height: 80rpx;
  background: #fff; color: #409EFF;
  border: 2rpx solid #409EFF; border-radius: 12rpx; font-size: 28rpx;
}
.add-record-btn {
  flex: 1; height: 80rpx; line-height: 80rpx;
  background: #409EFF; color: #fff;
  border-radius: 12rpx; font-size: 30rpx; border: none;
}
.empty { display: flex; justify-content: center; margin-top: 200rpx; }
.empty-text { color: #999; font-size: 28rpx; }
</style>
