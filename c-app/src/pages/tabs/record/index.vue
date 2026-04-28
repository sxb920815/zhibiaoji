<template>
  <view class="page">
    <!-- 选择指标集 -->
    <view class="section">
      <text class="section-label">选择指标集</text>
      <picker :range="projectOptions" @change="onProjectChange" class="picker">
        <text class="picker-text">{{ selectedProject ? selectedProject.name : '请选择指标集' }}</text>
      </picker>
    </view>

    <!-- 标签输入 -->
    <view v-if="selectedProject" class="section">
      <text class="section-label">记录内容</text>
      <view v-for="tag in selectedProject.tags" :key="tag.id" class="tag-row">
        <text class="tag-name">{{ tag.name }}</text>
        <input class="tag-value" v-model="formValues[tag.id]" :placeholder="'输入' + tag.name" />
      </view>
    </view>

    <!-- 拍照/上传 -->
    <view class="section">
      <text class="section-label">拍照识别</text>
      <view class="upload-area">
        <text class="upload-btn" @click="takePhoto">📷 拍照</text>
        <text class="upload-btn" @click="chooseImage">🖼 相册</text>
      </view>
      <image v-if="previewUrl" :src="previewUrl" class="preview" mode="aspectFit" />
    </view>

    <!-- 保存 -->
    <button v-if="selectedProject" class="save-btn" @click="handleSave">保存记录</button>
  </view>
</template>

<script>
import { getProjects, createRecord, uploadImage } from '../../../api'

const PROJECTS_CACHE = 'cached_projects'

export default {
  data() {
    return {
      projects: [],
      selectedProject: null,
      formValues: {},
      previewUrl: '',
      imageTempPath: ''
    }
  },
  computed: {
    projectOptions() {
      return this.projects.map(p => p.name)
    }
  },
  onShow() {
    const cached = uni.getStorageSync(PROJECTS_CACHE)
    if (cached) {
      this.projects = cached
      this.autoSelectProject()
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
      if (!userId) return
      if (!forceRefresh && uni.getStorageSync(PROJECTS_CACHE)) return
      try {
        const res = await getProjects(userId)
        this.projects = res.data || []
        uni.setStorageSync(PROJECTS_CACHE, this.projects)
        this.autoSelectProject()
      } catch (e) {
        console.error(e)
      }
    },
    autoSelectProject() {
      if (this.projects.length === 0) return
      const pid = uni.getStorageSync('selectedProjectId')
      if (pid) uni.removeStorageSync('selectedProjectId')
      let target = null
      if (pid) target = this.projects.find(p => p.id === pid)
      if (!target) target = this.projects[0]
      this.selectProject(target)
    },
    selectProject(project) {
      this.selectedProject = project
      const values = {}
      for (const tag of this.selectedProject.tags) {
        values[tag.id] = ''
      }
      this.formValues = values
    },
    onProjectChange(e) {
      this.selectProject(this.projects[e.detail.value])
    },
    takePhoto() {
      uni.chooseImage({
        count: 1,
        sourceType: ['camera'],
        success: (res) => this.handleImage(res.tempFilePaths[0])
      })
    },
    chooseImage() {
      uni.chooseImage({
        count: 1,
        sourceType: ['album'],
        success: (res) => this.handleImage(res.tempFilePaths[0])
      })
    },
    async handleImage(path) {
      this.previewUrl = path
      this.imageTempPath = path
      if (!this.selectedProject) {
        uni.showToast({ title: '请先选择指标集', icon: 'none' })
        return
      }
      uni.showLoading({ title: '识别中...' })
      try {
        const tagNames = this.selectedProject.tags.map(t => t.name).join(',')
        const userId = uni.getStorageSync('userId')
        const res = await uploadImage(userId, path, tagNames)
        // 解析AI结果，智能填入
        if (res.data?.aiResult) {
          this.fillAIResult(res.data.aiResult)
        }
        uni.hideLoading()
        uni.showToast({ title: '识别完成', icon: 'success' })
      } catch (e) {
        uni.hideLoading()
        console.error(e)
      }
    },
    fillAIResult(aiResult) {
      try {
        let json = aiResult.trim()
        // 去除 markdown 代码块
        if (json.startsWith('```')) {
          const start = json.indexOf('\n')
          const end = json.lastIndexOf('```')
          json = start >= 0 ? json.substring(start + 1, end).trim() : json.substring(3, end).trim()
        }
        // 如果非 { 开头，提取第一个 { 到最后 }
        if (!json.startsWith('{')) {
          const first = json.indexOf('{')
          const last = json.lastIndexOf('}')
          if (first >= 0 && last > first) json = json.substring(first, last + 1)
        }
        const parsed = JSON.parse(json)
        for (const tag of (this.selectedProject?.tags || [])) {
          if (parsed[tag.name]) {
            this.formValues[tag.id] = parsed[tag.name]
          }
        }
      } catch {
        console.log('AI result is not JSON, ignore auto-fill')
      }
    },
    async handleSave() {
      if (!this.selectedProject) {
        uni.showToast({ title: '请选择指标集', icon: 'none' })
        return
      }
      const values = Object.entries(this.formValues)
        .filter(([_, v]) => v.trim())
        .map(([tagId, value]) => ({ tagId: parseInt(tagId), value }))

      if (values.length === 0) {
        uni.showToast({ title: '请填写至少一个标签', icon: 'none' })
        return
      }

      const userId = uni.getStorageSync('userId')
      uni.showLoading({ title: '保存中...' })
      try {
        await createRecord(userId, {
          projectId: this.selectedProject.id,
          values
        })
        uni.hideLoading()
        uni.removeStorageSync('cached_records_' + this.selectedProject.id)
        uni.showToast({ title: '保存成功', icon: 'success' })
        const _projectId = this.selectedProject.id
        // 清空表单
        this.formValues = Object.fromEntries(
          Object.keys(this.formValues).map(k => [k, ''])
        )
        this.previewUrl = ''
        this.imageTempPath = ''
        setTimeout(() => {
          uni.reLaunch({ url: '/pages/project-detail/index?id=' + _projectId })
        }, 1000)
      } catch (e) {
        uni.hideLoading()
      }
    }
  }
}
</script>

<style scoped>
.page { padding: 20rpx 30rpx; padding-bottom: 100rpx; }
.section { margin-bottom: 30rpx; }
.section-label { font-size: 28rpx; color: #333; font-weight: bold; display: block; margin-bottom: 12rpx; }
.picker {
  background: #fff;
  border-radius: 8rpx;
  padding: 24rpx 20rpx;
  border: 2rpx solid #e8e8e8;
}
.picker-text { font-size: 28rpx; color: #333; }
.tag-row {
  display: flex;
  align-items: center;
  background: #fff;
  border-radius: 8rpx;
  padding: 16rpx 20rpx;
  margin-bottom: 12rpx;
  border: 2rpx solid #e8e8e8;
}
.tag-name {
  font-size: 28rpx;
  color: #409EFF;
  font-weight: bold;
  width: 140rpx;
  flex-shrink: 0;
}
.tag-value {
  flex: 1;
  font-size: 28rpx;
  padding: 0 10rpx;
  height: 60rpx;
}
.upload-area { display: flex; gap: 20rpx; }
.upload-btn {
  background: #fff;
  border: 2rpx dashed #409EFF;
  border-radius: 12rpx;
  padding: 30rpx 40rpx;
  font-size: 28rpx;
  color: #409EFF;
  text-align: center;
  flex: 1;
}
.preview {
  width: 100%;
  height: 400rpx;
  margin-top: 16rpx;
  border-radius: 8rpx;
  background: #f0f0f0;
}
.save-btn {
  width: 100%;
  height: 88rpx;
  line-height: 88rpx;
  background: #409EFF;
  color: #fff;
  border-radius: 44rpx;
  font-size: 32rpx;
  margin-top: 20rpx;
  border: none;
}
</style>
