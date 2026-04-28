<template>
  <view class="page">
    <!-- 选择器 -->
    <view class="filters">
      <view class="filter-item">
        <text class="filter-label">指标集</text>
        <picker :range="projectOptions" @change="onProjectChange" class="filter-picker">
          <text>{{ selectedName || '请选择' }}</text>
        </picker>
      </view>

      <view v-if="selectedProject" class="filter-item">
        <text class="filter-label">标签（多选）</text>
        <view class="tag-multi">
          <text
            v-for="tag in selectedProject.tags"
            :key="tag.id"
            class="tag-chip"
            :class="{ 'tag-chip-on': selectedTagIds.includes(tag.id) }"
            @click="toggleTag(tag.id)"
          >{{ tag.name }}</text>
        </view>
      </view>

      <view class="filter-item">
        <text class="filter-label">日期</text>
        <view class="date-tabs">
          <text
            v-for="d in dateRanges" :key="d.value"
            class="date-tab" :class="{ active: dateRange === d.value }"
            @click="switchDateRange(d.value)"
          >{{ d.label }}</text>
        </view>
      </view>
    </view>

    <!-- 图表区域 -->
    <view class="chart-card">
      <view v-if="!selectedTagIds.length" class="chart-empty">
        <text>选择标签查看统计</text>
      </view>

      <!-- 多个标签折线在同一个 SVG 中 -->
      <svg
        v-else
        viewBox="0 0 700 280"
        style="width: 100%; height: 560rpx; background: #fff; border-radius: 8rpx"
      >
        <!-- 网格线 -->
        <line v-for="n in 5" :key="'g'+n" :x1="60" :y1="30+(n-1)*58" :x2="680" :y2="30+(n-1)*58" stroke="#f0f0f0" stroke-width="1" />
        <!-- Y 轴标签 -->
        <text v-for="n in 5" :key="'y'+n" :x="54" :y="36+(n-1)*58" text-anchor="end" font-size="11" fill="#999">{{ yLabel(5-n) }}</text>
        <!-- X 轴标签 -->
        <text v-for="(pt,i) in allDates" :key="'x'+i" :x="xPos(i)" :y="275" text-anchor="middle" font-size="10" fill="#999">{{ formatDateLabel(pt) }}</text>

        <!-- 每条 tag 一条折线 -->
        <template v-for="(series, sidx) in chartSeries" :key="selectedTagIds[sidx]">
          <polyline :points="series.linePoints" fill="none" :stroke="colors[sidx % 6]" stroke-width="2" stroke-linejoin="round" />
          <circle v-for="(pt,i) in series.points" :key="'d'+sidx+'-'+i" :cx="xPos(i)" :cy="yPos(pt.value)" r="4" :fill="colors[sidx % 6]" />
        </template>
      </svg>

      <!-- 图例 -->
      <view v-if="chartSeries.length" class="legends">
        <view v-for="(series, sidx) in chartSeries" :key="'leg'+sidx" class="legend-item">
          <view class="legend-dot" :style="{ background: colors[sidx % 6] }" />
          <text class="legend-name">{{ series.tagName }}</text>
        </view>
      </view>
    </view>
  </view>
</template>

<script>
import { getProjects, getTagStats } from '../../../api'

const PROJECTS_CACHE = 'cached_projects'

export default {
  data() {
    return {
      projects: [],
      selectedProject: null,
      selectedTagIds: [],
      dateRange: '7d',
      dateRanges: [
        { label: '近7天', value: '7d' },
        { label: '近1月', value: '1m' },
        { label: '近1年', value: '1y' }
      ],
      colors: ['#409EFF', '#67C23A', '#E6A23C', '#F56C6C', '#909399', '#B37FEB'],
      tagSeriesData: {}
    }
  },
  computed: {
    projectOptions() {
      return this.projects.map(p => p.name)
    },
    selectedName() {
      return this.selectedProject?.name
    },
    allDates() {
      const set = new Set()
      for (const arr of Object.values(this.tagSeriesData)) {
        for (const p of (arr || [])) set.add(p.date)
      }
      return [...set].sort()
    },
    chartSeries() {
      return this.selectedTagIds.map((tid, idx) => {
        const tag = this.selectedProject.tags.find(t => t.id === tid)
        const raw = this.tagSeriesData[tid] || []
        const map = {}
        for (const p of raw) map[p.date] = p.value
        const points = this.allDates.map(d => ({ date: d, value: map[d] || 0 }))
        const linePoints = points.map((p, i) => `${this.xPos(i)},${this.yPos(p.value)}`).join(' ')
        return { tagName: tag?.name || '', points, linePoints }
      })
    },
    globalMax() {
      let m = 0
      for (const arr of Object.values(this.tagSeriesData)) {
        for (const p of (arr || [])) { if (p.value > m) m = p.value }
      }
      return Math.max(1, m * 1.2)
    }
  },
  onShow() {
    const cached = uni.getStorageSync(PROJECTS_CACHE)
    if (cached) {
      this.projects = cached
      if (!this.selectedProject && this.projects.length) {
        this.setProject(this.projects[0])
      }
      return
    }
    this.loadProjects()
  },
  onPullDownRefresh() {
    this.loadProjects(true).then(() => uni.stopPullDownRefresh())
  },
  methods: {
    xPos(idx) {
      const n = this.allDates.length
      if (n <= 1) return 370
      return 60 + (idx / (n - 1)) * 620
    },
    yPos(value) {
      return 30 + (1 - value / this.globalMax) * 232
    },
    yLabel(n) {
      const v = this.globalMax / 4 * n
      if (v >= 10000) return (v / 10000).toFixed(1) + 'w'
      if (v >= 1000) return (v / 1000).toFixed(1) + 'k'
      return Math.round(v).toString()
    },
    formatDateLabel(date) {
      return date ? date.substring(5) : ''
    },

    async loadProjects(forceRefresh) {
      const userId = uni.getStorageSync('userId')
      if (!userId) return
      if (!forceRefresh && uni.getStorageSync(PROJECTS_CACHE)) return
      try {
        const res = await getProjects(userId)
        this.projects = res.data || []
        uni.setStorageSync(PROJECTS_CACHE, this.projects)
        if (this.projects.length && !this.selectedProject) {
          this.setProject(this.projects[0])
        }
      } catch (e) { console.error(e) }
    },
    onProjectChange(e) {
      this.setProject(this.projects[e.detail.value])
    },
    setProject(project) {
      this.selectedProject = project
      this.selectedTagIds = []
      this.tagSeriesData = {}
      if (project?.tags) {
        // 默认全选
        this.selectedTagIds = project.tags.map(t => t.id)
        this.selectedTagIds.forEach(tid => this.fetchStats(tid))
      }
    },
    async toggleTag(tagId) {
      const idx = this.selectedTagIds.indexOf(tagId)
      if (idx >= 0) {
        this.selectedTagIds.splice(idx, 1)
      } else {
        this.selectedTagIds.push(tagId)
        await this.fetchStats(tagId, false)
      }
    },
    switchDateRange(value) {
      this.dateRange = value
      this.tagSeriesData = {}
      this.selectedTagIds.forEach(tid => this.fetchStats(tid, true))
    },
    async fetchStats(tagId, forceRefresh) {
      const cacheKey = `cached_stats_${tagId}_${this.dateRange}`
      if (!forceRefresh) {
        const cached = uni.getStorageSync(cacheKey)
        if (cached) {
          this.tagSeriesData = { ...this.tagSeriesData, [tagId]: cached }
          return
        }
      }
      try {
        const res = await getTagStats(tagId, this.dateRange)
        const data = res.data?.dataPoints || []
        uni.setStorageSync(cacheKey, data)
        this.tagSeriesData = { ...this.tagSeriesData, [tagId]: data }
      } catch (e) { console.error(e) }
    }
  }
}
</script>

<style scoped>
.page { padding: 20rpx 30rpx; }
.filters {
  background: #fff;
  border-radius: 12rpx;
  padding: 24rpx;
  margin-bottom: 20rpx;
  box-shadow: 0 2rpx 12rpx rgba(0,0,0,.06);
}
.filter-item { margin-bottom: 16rpx; }
.filter-item:last-child { margin-bottom: 0; }
.filter-label { font-size: 26rpx; color: #666; margin-right: 16rpx; display: block; margin-bottom: 8rpx; }
.filter-picker {
  display: inline-block;
  background: #f5f7fa;
  padding: 10rpx 24rpx;
  border-radius: 8rpx;
  font-size: 28rpx;
  color: #333;
}
.tag-multi { display: flex; flex-wrap: wrap; gap: 12rpx; }
.tag-chip {
  font-size: 24rpx;
  padding: 8rpx 24rpx;
  border-radius: 20rpx;
  background: #f0f2f5;
  color: #666;
  border: 2rpx solid transparent;
}
.tag-chip-on { background: #ecf5ff; color: #409EFF; border-color: #409EFF; }
.date-tabs { display: flex; }
.date-tab {
  font-size: 24rpx;
  padding: 8rpx 24rpx;
  border-radius: 20rpx;
  background: #f0f2f5;
  margin-right: 12rpx;
  color: #666;
}
.date-tab.active { background: #409EFF; color: #fff; }
.chart-card {
  background: #fff;
  border-radius: 12rpx;
  padding: 24rpx;
  box-shadow: 0 2rpx 12rpx rgba(0,0,0,.06);
}
.chart-empty {
  display: flex;
  justify-content: center;
  align-items: center;
  height: 400rpx;
  color: #999;
  font-size: 28rpx;
}
.legends {
  display: flex;
  justify-content: center;
  flex-wrap: wrap;
  gap: 24rpx;
  margin-top: 16rpx;
}
.legend-item {
  display: flex;
  align-items: center;
}
.legend-dot {
  width: 16rpx;
  height: 16rpx;
  border-radius: 50%;
  margin-right: 8rpx;
}
.legend-name { font-size: 24rpx; color: #333; }
</style>
