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
  return del('/records/' + id, { userId })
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
