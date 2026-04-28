<template>
  <view class="page">
    <view class="header">
      <text class="title">我的指标集</text>
      <text class="add-btn" @click="showAddDialog = true">+ 添加指标集</text>
    </view>

    <view v-if="projects.length === 0" class="empty">
      <text class="empty-text">暂无指标集，点击右上角添加</text>
    </view>

    <view v-for="item in projects" :key="item.id" class="card-wrapper">
      <view class="card-inner"
        :style="{ transform: 'translateX(' + (swipedId === item.id ? -120 : 0) + 'rpx)' }"
        @touchstart="onTouchStart($event, item.id)"
        @touchmove="onTouchMove($event, item.id)"
        @touchend="onTouchEnd($event, item.id)"
      >
        <view class="project-card" @click="goDetail(item)">
          <text class="project-name">{{ item.name }}</text>
          <view v-if="item.lastUpdatedAt" class="latest-row">
            <text class="latest-time">{{ item.lastUpdatedAt }}</text>
            <text v-for="val in (item.latestValues || [])" :key="val.tagId" class="latest-val">
              {{ val.tagName }}: {{ val.value }}
            </text>
          </view>
          <view v-else class="tag-row">
            <text v-for="tag in (item.tags || [])" :key="tag.id" class="tag-badge">{{ tag.name }}</text>
          </view>
        </view>
        <view class="delete-btn" @click.stop="handleDelete(item)">
          <text class="delete-text">删除</text>
        </view>
      </view>
    </view>

    <!-- 添加指标集弹窗 -->
    <view v-if="showAddDialog" class="modal-mask" @click.self="closeDialog">
      <view class="dialog-box">
        <text class="dialog-title">添加指标集</text>
        <input class="dialog-input" v-model="newProject.name" placeholder="指标集名称" />
        <view class="dialog-section">
          <text class="dialog-label">标签（至少一个）</text>
          <view v-for="(tag, idx) in newProject.tags" :key="idx" class="tag-input-row">
            <input class="tag-input" v-model="tag.name" placeholder="标签名" />
            <input class="tag-icon-input" v-model="tag.icon" placeholder="图标(可选)" />
            <text class="tag-del" @click="removeTag(idx)">✕</text>
          </view>
          <text class="add-tag-btn" @click="addTag">+ 添加标签</text>
        </view>
        <view class="dialog-actions">
          <text class="dialog-cancel" @click="closeDialog">取消</text>
          <text class="dialog-confirm" @click="handleCreate">保存</text>
        </view>
      </view>
    </view>
  </view>
</template>

<script>
import { getProjects, createProject, deleteProject } from '../../../api'

const CACHE_KEY = 'cached_projects'

export default {
  data() {
    return {
      projects: [],
      showAddDialog: false,
      newProject: {
        name: '',
        tags: [{ name: '', icon: '' }]
      },
      swipedId: null,
      touchStartX: 0,
      touchStartY: 0,
      touchMoved: false
    }
  },
  onShow() {
    const cached = uni.getStorageSync(CACHE_KEY)
    if (cached) {
      this.projects = cached
      return
    }
    this.loadProjects()
  },
  onPullDownRefresh() {
    this.loadProjects(true).then(() => uni.stopPullDownRefresh())
  },
  methods: {
    async loadProjects(forceRefresh) {
      const userId = uni.getStorageSync('userId')
      if (!userId) {
        uni.reLaunch({ url: '/pages/login/index' })
        return
      }
      if (!forceRefresh && uni.getStorageSync(CACHE_KEY)) return
      try {
        const res = await getProjects(userId)
        this.projects = res.data || []
        uni.setStorageSync(CACHE_KEY, this.projects)
      } catch (e) {
        console.error(e)
      }
    },
    onTouchStart(e, id) {
      this.touchStartX = e.touches[0].clientX
      this.touchStartY = e.touches[0].clientY
      this.touchMoved = false
    },
    onTouchMove(e, id) {
      const dx = e.touches[0].clientX - this.touchStartX
      const dy = e.touches[0].clientY - this.touchStartY
      if (Math.abs(dy) > Math.abs(dx)) return
      this.touchMoved = true
      if (dx < 0) {
        this.swipedId = id
      } else if (this.swipedId === id) {
        this.swipedId = null
      }
    },
    onTouchEnd(e, id) {
      if (this.swipedId !== id && !this.touchMoved) {
        // tap on a non-swiped card — navigate
      }
    },
    closeSwipe() {
      this.swipedId = null
    },
    async handleDelete(item) {
      this.swipedId = null
      const res = await new Promise((resolve) => {
        uni.showModal({
          title: '确认删除',
          content: '确定要删除指标集「' + item.name + '」吗？删除后相关记录也将被删除。',
          success: (r) => resolve(r.confirm)
        })
      })
      if (!res) return

      const userId = uni.getStorageSync('userId')
      try {
        await deleteProject(item.id, userId)
        uni.removeStorageSync(CACHE_KEY)
        this.projects = this.projects.filter(p => p.id !== item.id)
        uni.setStorageSync(CACHE_KEY, this.projects)
        uni.showToast({ title: '已删除', icon: 'success' })
      } catch (e) {
        console.error(e)
      }
    },
    addTag() {
      if (this.newProject.tags.length >= 20) return
      this.newProject.tags.push({ name: '', icon: '' })
    },
    removeTag(idx) {
      if (this.newProject.tags.length <= 1) return
      this.newProject.tags.splice(idx, 1)
    },
    async handleCreate() {
      if (!this.newProject.name.trim()) {
        uni.showToast({ title: '请输入指标集名称', icon: 'none' })
        return
      }
      const validTags = this.newProject.tags.filter(t => t.name.trim())
      if (validTags.length === 0) {
        uni.showToast({ title: '至少需要一个标签', icon: 'none' })
        return
      }
      const userId = uni.getStorageSync('userId')
      uni.showLoading({ title: '创建中...' })
      try {
        const res = await createProject(userId, {
          name: this.newProject.name,
          tags: validTags.map(t => ({ name: t.name, icon: t.icon || null }))
        })
        uni.hideLoading()
        uni.removeStorageSync(CACHE_KEY)
        this.closeDialog()
        uni.navigateTo({ url: '/pages/project-detail/index?id=' + res.data.id })
      } catch (e) {
        uni.hideLoading()
      }
    },
    goDetail(project) {
      if (this.swipedId !== null) {
        this.swipedId = null
        return
      }
      uni.navigateTo({ url: '/pages/project-detail/index?id=' + project.id })
    },
    closeDialog() {
      this.showAddDialog = false
      this.newProject = { name: '', tags: [{ name: '', icon: '' }] }
    }
  }
}
</script>

<style scoped>
.page { padding: 20rpx 30rpx; }
.header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 30rpx;
}
.title { font-size: 36rpx; font-weight: bold; color: #333; }
.add-btn { font-size: 28rpx; color: #409EFF; }
.empty {
  display: flex;
  justify-content: center;
  margin-top: 200rpx;
}
.empty-text { color: #999; font-size: 28rpx; }

.card-wrapper {
  overflow: hidden;
  margin-bottom: 20rpx;
  border-radius: 12rpx;
}
.card-inner {
  display: flex;
  transition: transform 0.2s;
}
.project-card {
  flex-shrink: 0;
  width: 100%;
  background: #fff;
  border-radius: 12rpx;
  padding: 30rpx;
  box-shadow: 0 2rpx 12rpx rgba(0,0,0,.06);
}
.project-name { font-size: 32rpx; font-weight: bold; color: #333; }
.tag-row { display: flex; flex-wrap: wrap; margin-top: 16rpx; }
.latest-row { margin-top: 12rpx; }
.latest-time { font-size: 22rpx; color: #999; display: block; margin-bottom: 8rpx; }
.latest-val {
  font-size: 26rpx;
  color: #409EFF;
  margin-right: 20rpx;
  display: inline-block;
  font-weight: bold;
}
.tag-badge {
  background: #ecf5ff;
  color: #409EFF;
  font-size: 24rpx;
  padding: 6rpx 18rpx;
  border-radius: 20rpx;
  margin-right: 10rpx;
  margin-bottom: 6rpx;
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

.dialog-box {
  background: #fff;
  border-radius: 16rpx;
  padding: 40rpx;
  width: 600rpx;
}
.dialog-title { font-size: 34rpx; font-weight: bold; margin-bottom: 30rpx; display: block; }
.dialog-input {
  height: 72rpx;
  border: 2rpx solid #e0e0e0;
  border-radius: 8rpx;
  padding: 0 20rpx;
  font-size: 28rpx;
  margin-bottom: 20rpx;
}
.dialog-section { margin-top: 20rpx; }
.dialog-label { font-size: 26rpx; color: #666; margin-bottom: 16rpx; display: block; }
.tag-input-row { display: flex; align-items: center; margin-bottom: 12rpx; }
.tag-input {
  flex: 1;
  height: 60rpx;
  border: 2rpx solid #e0e0e0;
  border-radius: 8rpx;
  padding: 0 16rpx;
  font-size: 26rpx;
}
.tag-icon-input {
  width: 160rpx;
  height: 60rpx;
  border: 2rpx solid #e0e0e0;
  border-radius: 8rpx;
  padding: 0 16rpx;
  font-size: 26rpx;
  margin-left: 10rpx;
}
.tag-del {
  font-size: 28rpx;
  color: #F56C6C;
  margin-left: 10rpx;
  padding: 10rpx;
}
.add-tag-btn {
  font-size: 26rpx;
  color: #409EFF;
  display: inline-block;
  margin-top: 10rpx;
}
.dialog-actions {
  display: flex;
  justify-content: flex-end;
  margin-top: 40rpx;
  gap: 30rpx;
}
.dialog-cancel { font-size: 30rpx; color: #999; padding: 10rpx 20rpx; }
.dialog-confirm { font-size: 30rpx; color: #409EFF; font-weight: bold; padding: 10rpx 20rpx; }
.modal-mask {
  position: fixed;
  top: 0; left: 0; right: 0; bottom: 0;
  background: rgba(0,0,0,.4);
  display: flex;
  align-items: center;
  justify-content: center;
  z-index: 999;
}
</style>
