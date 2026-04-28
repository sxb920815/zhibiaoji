import { get, post, del } from './request'

// === 认证 ===
export function wxLogin(code) {
  return post('/auth/login', { code })
}

export function sendSms(phone) {
  return post('/auth/send-sms', { phone })
}

export function phoneLogin(phone, code) {
  return post('/auth/phone-login', { phone, code })
}

export function autoLogin() {
  return post('/auth/auto-login')
}

// === 项目 ===
export function getProjects(userId) {
  return get('/projects', { userId })
}

export function getProject(id) {
  return get('/projects/' + id)
}

export function createProject(userId, data) {
  return post('/projects?userId=' + userId, data)
}

export function deleteProject(id, userId) {
  return del('/projects/' + id, { userId })
}

// === 记录 ===
export function getRecords(projectId) {
  return get('/records', { projectId })
}

export function createRecord(userId, data) {
  return post('/records?userId=' + userId, data)
}

export function deleteRecord(id, userId) {
  return del('/records/' + id + '?userId=' + userId)
}

// === 图片上传 ===
export function uploadImage(userId, tempFilePath, tagNames) {
  return new Promise((resolve, reject) => {
    const token = uni.getStorageSync('token')
    const header = {}
    if (token) header['Authorization'] = 'Bearer ' + token

    uni.uploadFile({
      url: '/api/images/upload?userId=' + userId + '&tagNames=' + encodeURIComponent(tagNames || ''),
      filePath: tempFilePath,
      name: 'file',
      header,
      success(res) {
        try {
          const data = JSON.parse(res.data)
          if (data.code === 200) {
            resolve(data)
          } else {
            uni.showToast({ title: data.message || '上传失败', icon: 'none' })
            reject(new Error(data.message))
          }
        } catch (e) {
          reject(e)
        }
      },
      fail(err) {
        uni.showToast({ title: '上传失败', icon: 'none' })
        reject(err)
      }
    })
  })
}

// === 统计 ===
export function getTagStats(tagId, dateRange) {
  return get('/stats/tag', { tagId, dateRange: dateRange || '7d' })
}

export function getProjectStats(projectId, dateRange) {
  return get('/stats/project', { projectId, dateRange: dateRange || '7d' })
}

// === 导入 ===
export function previewImport(projectId, content, filePath) {
  if (content !== null && content !== undefined) {
    // 文本输入模式
    return post('/projects/' + projectId + '/import/preview?content=' + encodeURIComponent(content))
  }
  // 文件上传模式
  return new Promise((resolve, reject) => {
    const token = uni.getStorageSync('token')
    const header = {}
    if (token) header['Authorization'] = 'Bearer ' + token

    uni.uploadFile({
      url: '/api/projects/' + projectId + '/import/preview',
      filePath,
      name: 'file',
      header,
      success(res) {
        try {
          const data = JSON.parse(res.data)
          if (data.code === 200) {
            resolve(data)
          } else {
            uni.showToast({ title: data.message || '识别失败', icon: 'none' })
            reject(new Error(data.message))
          }
        } catch (e) { reject(e) }
      },
      fail(err) {
        uni.showToast({ title: '网络错误', icon: 'none' })
        reject(err)
      }
    })
  })
}

export function confirmImport(projectId, userId, records) {
  return post('/projects/' + projectId + '/import/confirm?userId=' + userId, {
    projectId,
    records
  })
}
