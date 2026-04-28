<template>
  <view class="login-page">
    <view class="logo-area">
      <text class="logo-text">LabEdit</text>
      <text class="logo-sub">随手记</text>
    </view>

    <!-- H5 手机号登录 -->
    <view class="form-area">
      <view class="input-group">
        <text class="label">手机号</text>
        <input
          class="input"
          v-model="phone"
          type="number"
          maxlength="11"
          placeholder="请输入手机号"
          placeholder-class="ph"
        />
      </view>
      <view class="input-group code-row">
        <view class="code-input-wrap">
          <text class="label">验证码</text>
          <input
            class="input"
            v-model="code"
            type="number"
            maxlength="6"
            placeholder="输入验证码"
            placeholder-class="ph"
          />
        </view>
        <text class="send-code-btn" :class="{ counting: countdown > 0 }" @click="handleSendSms">
          {{ countdown > 0 ? countdown + 's' : '发送验证码' }}
        </text>
      </view>

      <button class="login-btn" @click="handlePhoneLogin">登 录</button>
      <view class="divider">
        <text class="divider-text">或</text>
      </view>
      <button class="wx-btn" open-type="getPhoneNumber" @getphonenumber="handleWxLogin">
        微信一键登录
      </button>
    </view>
  </view>
</template>

<script>
import { phoneLogin, wxLogin, sendSms, autoLogin } from '../../api'

export default {
  data() {
    return {
      phone: '',
      code: '',
      countdown: 0,
      countdownTimer: null
    }
  },
  onUnload() {
    if (this.countdownTimer) clearInterval(this.countdownTimer)
  },
  onLoad() {
    this.tryAutoLogin()
  },
  methods: {
    async tryAutoLogin() {
      const token = uni.getStorageSync('token')
      if (!token) return

      try {
        const res = await autoLogin()
        if (res.data && res.data.user) {
          this.saveLoginState(res.data)
          uni.switchTab({ url: '/pages/tabs/projects/index' })
        }
      } catch (e) {
        // token 无效或已过期，清除本地数据
        uni.removeStorageSync('token')
        uni.removeStorageSync('userInfo')
        uni.removeStorageSync('userId')
        // #ifdef MP-WEIXIN
        this.autoWxLogin()
        // #endif
      }
    },
    async handleSendSms() {
      if (this.countdown > 0) return
      if (!this.phone || this.phone.length < 11) {
        uni.showToast({ title: '请输入正确手机号', icon: 'none' })
        return
      }
      try {
        await sendSms(this.phone)
        uni.showToast({ title: '验证码已发送', icon: 'success' })
        this.countdown = 60
        this.countdownTimer = setInterval(() => {
          this.countdown--
          if (this.countdown <= 0) {
            clearInterval(this.countdownTimer)
            this.countdownTimer = null
          }
        }, 1000)
      } catch (e) {
        console.error(e)
      }
    },
    async handlePhoneLogin() {
      if (!this.phone || this.phone.length < 11) {
        uni.showToast({ title: '请输入正确手机号', icon: 'none' })
        return
      }
      if (!this.code) {
        uni.showToast({ title: '请输入验证码', icon: 'none' })
        return
      }
      uni.showLoading({ title: '登录中...' })
      try {
        const res = await phoneLogin(this.phone, this.code)
        this.saveLoginState(res.data)
        uni.switchTab({ url: '/pages/tabs/projects/index' })
      } catch (e) {
        console.error(e)
      } finally {
        uni.hideLoading()
      }
    },
    async handleWxLogin(e) {
      // 小程序一键登录
      if (e.detail?.code) {
        uni.showLoading({ title: '登录中...' })
        try {
          const res = await wxLogin(e.detail.code)
          this.saveLoginState(res.data)
          uni.switchTab({ url: '/pages/tabs/projects/index' })
        } catch (err) {
          console.error(err)
        } finally {
          uni.hideLoading()
        }
      }
    },
    async autoWxLogin() {
      // 小程序自动登录 (调用 wx.login 获取 code)
      uni.showLoading({ title: '登录中...' })
      try {
        const { code } = await uni.login()
        const res = await wxLogin(code)
        this.saveLoginState(res.data)
        uni.switchTab({ url: '/pages/tabs/projects/index' })
      } catch (e) {
        console.error('微信登录失败', e)
      } finally {
        uni.hideLoading()
      }
    },
    saveLoginState(data) {
      uni.setStorageSync('token', data.token)
      uni.setStorageSync('userInfo', data.user)
      uni.setStorageSync('userId', data.user.id)
    }
  }
}
</script>

<style scoped>
.login-page {
  min-height: 100vh;
  background: linear-gradient(180deg, #409EFF 0%, #2d7fd3 40%, #f5f5f5 40%);
  display: flex;
  flex-direction: column;
  align-items: center;
  padding: 60rpx 40rpx;
}
.logo-area {
  display: flex;
  flex-direction: column;
  align-items: center;
  margin-top: 80rpx;
  margin-bottom: 60rpx;
}
.logo-text {
  font-size: 48rpx;
  font-weight: bold;
  color: #fff;
}
.logo-sub {
  font-size: 28rpx;
  color: rgba(255,255,255,.8);
  margin-top: 10rpx;
}
.form-area {
  width: 100%;
  background: #fff;
  border-radius: 16rpx;
  padding: 40rpx;
  box-sizing: border-box;
  box-shadow: 0 4rpx 20rpx rgba(0,0,0,.08);
}
.input-group {
  margin-bottom: 30rpx;
}
.label {
  font-size: 28rpx;
  color: #333;
  margin-bottom: 10rpx;
  display: block;
}
.input {
  height: 80rpx;
  border-bottom: 2rpx solid #e8e8e8;
  font-size: 32rpx;
  padding: 0 10rpx;
}
.ph {
  color: #bbb;
  font-size: 28rpx;
}
.code-row {
  display: flex;
  align-items: flex-end;
}
.code-input-wrap {
  flex: 1;
}
.send-code-btn {
  font-size: 26rpx;
  color: #409EFF;
  margin-left: 20rpx;
  padding-bottom: 16rpx;
  white-space: nowrap;
  border: 2rpx solid #409EFF;
  border-radius: 8rpx;
  padding: 10rpx 16rpx;
}
.send-code-btn.counting {
  color: #999;
  border-color: #ddd;
}
.login-btn {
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
.login-btn:active {
  background: #3a8ee6;
}
.divider {
  display: flex;
  align-items: center;
  margin: 30rpx 0;
}
.divider::before, .divider::after {
  content: '';
  flex: 1;
  height: 1rpx;
  background: #e0e0e0;
}
.divider-text {
  padding: 0 20rpx;
  color: #999;
  font-size: 26rpx;
}
.wx-btn {
  width: 100%;
  height: 88rpx;
  line-height: 88rpx;
  background: #07C160;
  color: #fff;
  border-radius: 44rpx;
  font-size: 30rpx;
  border: none;
}
.wx-btn:active {
  background: #06ad56;
}
</style>
