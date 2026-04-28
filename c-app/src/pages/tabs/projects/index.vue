<template>
  <view class="page">
    <view class="header">
      <text class="title">我的指标集</text>
      <text class="add-btn" @click="showAddDialog = true">+ 添加指标集</text>
    </view>

    <view v-if="projects.length === 0" class="empty">
      <text class="empty-text">暂无指标集，点击右上角添加</text>
    </view>

    <view v-for="item in projects" :key="item.id" class="project-card" @click="goDetail(item)">
      <text class="project-name">{{ item.name }}</text>
      <view class="tag-row">
        <text v-for="tag in (item.tags || [])" :key="tag.id" class="tag-badge">{{ tag.name }}</text>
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
import { getProjects, createProject } from '../../../api'

const CACHE_KEY = 'cached_projects'

export default {
  data() {
    return {
      projects: [],
      showAddDialog: false,
      newProject: {
        name: '',
        tags: [{ name: '', icon: '' }]
      }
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
      // 有缓存且非强制刷新则跳过
      if (!forceRefresh && uni.getStorageSync(CACHE_KEY)) return
      try {
        const res = await getProjects(userId)
        this.projects = res.data || []
        uni.setStorageSync(CACHE_KEY, this.projects)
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
        // 进入指标集详情
        uni.navigateTo({ url: '/pages/project-detail/index?id=' + res.data.id })
      } catch (e) {
        uni.hideLoading()
      }
    },
    goDetail(project) {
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
.project-card {
  background: #fff;
  border-radius: 12rpx;
  padding: 30rpx;
  margin-bottom: 20rpx;
  box-shadow: 0 2rpx 12rpx rgba(0,0,0,.06);
}
.project-name { font-size: 32rpx; font-weight: bold; color: #333; }
.tag-row { display: flex; flex-wrap: wrap; margin-top: 16rpx; }
.tag-badge {
  background: #ecf5ff;
  color: #409EFF;
  font-size: 24rpx;
  padding: 6rpx 18rpx;
  border-radius: 20rpx;
  margin-right: 10rpx;
  margin-bottom: 6rpx;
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
