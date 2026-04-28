// 封装 uni.request，统一错误处理
function request(options) {
  return new Promise((resolve, reject) => {
    const token = uni.getStorageSync('token')
    const header = { ...options.header }
    if (token) {
      header['Authorization'] = 'Bearer ' + token
    }

    uni.request({
      url: '/api' + options.url,
      method: options.method || 'GET',
      data: options.data,
      header,
      success(res) {
        if (res.statusCode === 200 && res.data.code === 200) {
          resolve(res.data)
        } else if (res.statusCode === 401) {
          uni.removeStorageSync('token')
          uni.removeStorageSync('userInfo')
          uni.reLaunch({ url: '/pages/login/index' })
          reject(new Error('未登录'))
        } else {
          const msg = res.data?.message || '请求失败'
          uni.showToast({ title: msg, icon: 'none' })
          reject(new Error(msg))
        }
      },
      fail(err) {
        uni.showToast({ title: '网络错误', icon: 'none' })
        reject(err)
      }
    })
  })
}

export function get(url, data) {
  return request({ url, data, method: 'GET' })
}

export function post(url, data) {
  return request({ url, data, method: 'POST' })
}

export function del(url, data) {
  return request({ url, data, method: 'DELETE' })
}
