<template>
  <view class="page">
    <view class="header">
      <text class="title">批量导入</text>
      <text class="subtitle">项目：{{ projectName }}</text>
    </view>

    <view class="tabs">
      <view class="tab" :class="{ active: mode === 'text' }" @click="mode = 'text'">文本输入</view>
      <view class="tab" :class="{ active: mode === 'file' }" @click="mode = 'file'">上传文件</view>
    </view>

    <!-- 文本输入 -->
    <view v-if="mode === 'text'" class="section">
      <view id="ta-wrapper"></view>
      <button class="analyze-btn" @click="doAnalyze" :disabled="!textContent.trim() || loading">
        {{ loading ? 'AI识别中...' : '智能识别' }}
      </button>
    </view>

    <!-- 文件上传 -->
    <view v-if="mode === 'file'" class="section">
      <view class="file-area" @click="chooseFile">
        <text class="file-icon">📄</text>
        <text class="file-hint">点击选择文件（.txt / .xlsx）</text>
        <text v-if="fileName" class="file-name">{{ fileName }}</text>
      </view>
      <button class="analyze-btn" @click="doAnalyze" :disabled="!filePath || loading">
        {{ loading ? 'AI识别中...' : '智能识别' }}
      </button>
    </view>

    <!-- 预览结果表格 -->
    <view v-if="previewRecords.length > 0" class="preview-section">
      <text class="section-title">识别结果（可编辑，共 {{ previewRecords.length }} 条）</text>

      <scroll-view scroll-x class="table-scroll" v-if="tagColumns.length > 0">
        <view class="table">
          <view class="table-row table-header">
            <text class="td td-seq">序号</text>
            <text class="td td-date">日期</text>
            <text v-for="col in tagColumns" :key="col.tagId" class="td td-tag">{{ col.tagName }}</text>
            <text class="td td-action">删除</text>
          </view>
          <view v-for="(rec, recIdx) in previewRecords" :key="recIdx" class="table-row">
            <text class="td td-seq">{{ recIdx + 1 }}</text>
            <view class="td td-date">
              <input class="cell-input" v-model="rec.date" placeholder="日期" />
            </view>
            <view v-for="(v, valIdx) in rec.values" :key="v.tagId" class="td td-tag">
              <input class="cell-input" v-model="rec.values[valIdx].value" :placeholder="v.tagName" />
            </view>
            <view class="td td-action">
              <text class="row-delete" @click="removeRecord(recIdx)">✕</text>
            </view>
          </view>
        </view>
      </scroll-view>

      <button class="confirm-btn" @click="doConfirm">确认导入 ({{ previewRecords.length }} 条)</button>
    </view>

    <view v-if="previewRecords.length === 0 && !loading" class="empty-section">
      <text class="empty-text">选择输入方式后点击"智能识别"</text>
    </view>
  </view>
</template>

<script>
import { previewImport, confirmImport } from '../../api'

export default {
  data() {
    return {
      projectId: null,
      projectName: '',
      mode: 'text',
      textContent: '',
      filePath: '',
      fileName: '',
      loading: false,
      previewRecords: []
    }
  },
  computed: {
    tagColumns() {
      if (this.previewRecords.length === 0) return []
      return this.previewRecords[0].values || []
    }
  },
  onLoad(options) {
    this.projectId = parseInt(options.projectId)
    this.projectName = options.projectName || '未知项目'
    uni.setNavigationBarTitle({ title: '批量导入 - ' + this.projectName })
  },
  mounted() {
    this.$nextTick(() => {
      // #ifdef H5
      const wrapper = document.getElementById('ta-wrapper')
      if (!wrapper) return
      const ta = document.createElement('textarea')
      ta.className = 'native-textarea'
      ta.placeholder = '粘贴文本内容，每行一条记录\n例如：\n3.3 160/119\n3.4 156/116 71'
      ta.addEventListener('input', () => {
        this.textContent = ta.value
        ta.style.height = 'auto'
        ta.style.height = Math.max(ta.scrollHeight, 300) + 'px'
      })
      ta.value = this.textContent || ''
      wrapper.appendChild(ta)
      // #endif

      // #ifndef H5
      // 小程序使用 uni-app textarea，无需特殊处理
      // #endif
    })
  },
  methods: {
    chooseFile() {
      // #ifdef H5
      const input = document.createElement('input')
      input.type = 'file'
      input.accept = '.txt,.xlsx,.xls'
      input.onchange = (e) => {
        const file = e.target.files[0]
        if (file) {
          this.fileName = file.name
          this.filePath = file
        }
      }
      input.click()
      // #endif
      // #ifndef H5
      uni.chooseMessageFile({
        count: 1,
        type: 'file',
        extension: ['.txt', '.xlsx', '.xls'],
        success: (res) => {
          const f = res.tempFiles[0]
          this.fileName = f.name
          this.filePath = f.path
        }
      })
      // #endif
    },

    async doAnalyze() {
      const userId = uni.getStorageSync('userId')
      if (!userId) {
        uni.showToast({ title: '请先登录', icon: 'none' })
        return
      }

      uni.showLoading({ title: 'AI识别中...', mask: true })
      this.loading = true
      try {
        let res
        if (this.mode === 'text') {
          res = await previewImport(this.projectId, this.textContent, null)
        } else {
          res = await previewImport(this.projectId, null, this.filePath)
        }
        const records = res.data || []
        this.previewRecords = records.map(r => ({
          date: r.date || '',
          values: (r.values || []).map(v => ({
            tagId: v.tagId,
            tagName: v.tagName,
            value: v.value || ''
          }))
        }))
        if (this.previewRecords.length === 0) {
          uni.showToast({ title: '未识别到记录', icon: 'none' })
        } else {
          uni.showToast({ title: `识别到 ${this.previewRecords.length} 条记录`, icon: 'success' })
        }
      } catch (e) {
        console.error(e)
      } finally {
        uni.hideLoading()
        this.loading = false
      }
    },

    removeRecord(idx) {
      this.previewRecords.splice(idx, 1)
    },

    async doConfirm() {
      const userId = uni.getStorageSync('userId')
      uni.showLoading({ title: '导入中...', mask: true })
      try {
        const importRecords = this.previewRecords.map(r => ({
          date: r.date,
          values: r.values.map(v => ({
            tagId: v.tagId,
            value: v.value
          }))
        }))
        const res = await confirmImport(this.projectId, userId, importRecords)
        uni.hideLoading()
        uni.showToast({ title: `成功导入 ${res.data?.imported || 0} 条记录`, icon: 'success' })
        uni.removeStorageSync('cached_records_' + this.projectId)
        setTimeout(() => {
          uni.reLaunch({ url: '/pages/project-detail/index?id=' + this.projectId })
        }, 1000)
      } catch (e) {
        uni.hideLoading()
        console.error(e)
      }
    }
  }
}
</script>

<style scoped>
.page {
  padding: 20rpx 30rpx;
  padding-bottom: 120rpx;
  min-height: 100vh;
  background: #f5f5f5;
}
.header { margin-bottom: 30rpx; }
.title {
  font-size: 36rpx;
  font-weight: bold;
  color: #333;
  display: block;
}
.subtitle {
  font-size: 26rpx;
  color: #999;
  margin-top: 8rpx;
}

.tabs {
  display: flex;
  background: #fff;
  border-radius: 12rpx;
  overflow: hidden;
  margin-bottom: 30rpx;
}
.tab {
  flex: 1;
  text-align: center;
  padding: 24rpx 0;
  font-size: 28rpx;
  color: #666;
}
.tab.active {
  background: #409EFF;
  color: #fff;
  font-weight: bold;
}

.section { margin-bottom: 30rpx; }

.file-area {
  background: #fff;
  border: 2rpx dashed #409EFF;
  border-radius: 12rpx;
  padding: 60rpx 30rpx;
  text-align: center;
  margin-bottom: 20rpx;
}
.file-icon { font-size: 60rpx; display: block; margin-bottom: 12rpx; }
.file-hint { font-size: 28rpx; color: #999; }
.file-name { font-size: 26rpx; color: #409EFF; display: block; margin-top: 12rpx; }

.analyze-btn {
  width: 100%;
  height: 88rpx;
  line-height: 88rpx;
  background: #409EFF;
  color: #fff;
  border-radius: 44rpx;
  font-size: 30rpx;
  border: none;
}
.analyze-btn[disabled] { background: #ccc; }

.preview-section { margin-top: 30rpx; }
.section-title {
  font-size: 30rpx;
  font-weight: bold;
  color: #333;
  display: block;
  margin-bottom: 20rpx;
}

/* 表格 */
.table-scroll { width: 100%; overflow-x: auto; white-space: nowrap; }
.table {
  display: inline-block;
  min-width: 100%;
  background: #fff;
  border-radius: 12rpx;
  overflow: hidden;
  border: 2rpx solid #e8e8e8;
}
.table-row { display: flex; border-bottom: 1rpx solid #f0f0f0; }
.table-row:last-child { border-bottom: none; }
.table-header { background: #f5f7fa; font-weight: bold; }
.td {
  padding: 16rpx 12rpx;
  font-size: 26rpx;
  color: #333;
  border-right: 1rpx solid #f0f0f0;
  display: flex;
  align-items: center;
  min-height: 60rpx;
  box-sizing: border-box;
}
.td:last-child { border-right: none; }
.td-seq { width: 80rpx; flex-shrink: 0; justify-content: center; }
.td-date { width: 200rpx; flex-shrink: 0; }
.td-tag { width: 180rpx; flex-shrink: 0; }
.td-action { width: 80rpx; flex-shrink: 0; justify-content: center; }
.table-header .td { font-size: 26rpx; color: #666; }
.cell-input {
  width: 100%;
  height: 52rpx;
  font-size: 26rpx;
  border: 1rpx solid #e8e8e8;
  border-radius: 6rpx;
  padding: 4rpx 8rpx;
  box-sizing: border-box;
}
.row-delete { font-size: 28rpx; color: #F56C6C; padding: 4rpx 8rpx; }

.confirm-btn {
  width: 100%;
  height: 88rpx;
  line-height: 88rpx;
  background: #67C23A;
  color: #fff;
  border-radius: 44rpx;
  font-size: 30rpx;
  margin-top: 30rpx;
  border: none;
}

.empty-section { display: flex; justify-content: center; padding-top: 200rpx; }
.empty-text { color: #999; font-size: 28rpx; }
</style>
<style>
.native-textarea {
  width: 100%;
  min-height: 60vh;
  background: #fff;
  border-radius: 12rpx;
  padding: 24rpx;
  font-size: 28rpx;
  box-sizing: border-box;
  border: 2rpx solid #e8e8e8;
  display: block;
  resize: vertical;
  outline: none;
  line-height: 1.6;
  color: #333;
}
</style>
