<script>
import { autoLogin } from './api'

export default {
  onLaunch() {
    console.log('App Launch')
    this.checkAutoLogin()
  },
  onShow() {
    console.log('App Show')
  },
  methods: {
    async checkAutoLogin() {
      const token = uni.getStorageSync('token')
      if (!token) return

      try {
        const res = await autoLogin()
        if (res.data && res.data.user) {
          uni.setStorageSync('token', res.data.token)
          uni.setStorageSync('userInfo', res.data.user)
          uni.setStorageSync('userId', res.data.user.id)
        }
      } catch (e) {
        uni.removeStorageSync('token')
        uni.removeStorageSync('userInfo')
        uni.removeStorageSync('userId')
      }
    }
  }
}
</script>

<style>
page {
  background-color: #f5f5f5;
  font-size: 14px;
  color: #333;
}
</style>
