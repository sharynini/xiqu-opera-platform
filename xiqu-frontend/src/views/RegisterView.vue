<template>
  <div class="register-page">
    <!-- 背景装饰 -->
    <div class="bg-decoration">
      <div class="decoration-left"></div>
      <div class="decoration-right"></div>
    </div>

    <!-- 注册卡片 -->
    <div class="register-container">
      <div class="register-card">
        <!-- 标题区域 -->
        <div class="card-header">
          <div class="header-decoration">
            <span class="decoration-line"></span>
            <span class="decoration-icon">🎭</span>
            <span class="decoration-line"></span>
          </div>
          <h1 class="register-title">戏曲文化交流平台</h1>
          <p class="register-subtitle">创建账号 · 开启戏曲之旅</p>
        </div>

        <!-- 表单区域 -->
        <el-form :model="registerForm" class="register-form" ref="registerFormRef" autocomplete="off">
          <el-form-item>
            <div class="input-wrapper">
              <el-icon class="input-icon"><User /></el-icon>
              <el-input
                v-model="registerForm.username"
                placeholder="请输入用户名"
                size="large"
                class="custom-input"
                autocomplete="off"
              />
            </div>
          </el-form-item>

          <el-form-item>
            <div class="input-wrapper">
              <el-icon class="input-icon"><Lock /></el-icon>
              <el-input
                v-model="registerForm.password"
                type="password"
                placeholder="请输入密码（8-32 位，含字母和数字）"
                size="large"
                class="custom-input"
                autocomplete="off"
              />
            </div>
          </el-form-item>

          <el-form-item>
            <div class="input-wrapper">
              <el-icon class="input-icon"><Lock /></el-icon>
              <el-input
                v-model="registerForm.confirmPassword"
                type="password"
                placeholder="请再次输入密码"
                size="large"
                class="custom-input"
                autocomplete="off"
              />
            </div>
          </el-form-item>

          <el-form-item>
            <div class="input-wrapper">
              <el-icon class="input-icon"><Message /></el-icon>
              <el-input
                v-model="registerForm.email"
                type="email"
                placeholder="请输入邮箱"
                size="large"
                class="custom-input"
                autocomplete="off"
              />
            </div>
          </el-form-item>

          <el-form-item>
            <div class="captcha-row">
              <el-input
                v-model="registerForm.captchaCode"
                placeholder="请输入验证码"
                size="large"
                class="custom-input captcha-input"
                maxlength="4"
                autocomplete="off"
              />
              <img
                :src="captchaImage"
                class="captcha-img"
                title="点击刷新"
                @click="fetchCaptcha"
              />
            </div>
          </el-form-item>

          <el-form-item class="agreement-item">
            <el-checkbox v-model="registerForm.agreed" class="agreement-checkbox">
              <span class="agreement-text">
                我已阅读并同意
                <a href="/agreement" target="_blank" class="agreement-link">《用户服务协议》</a>
                和
                <a href="/privacy" target="_blank" class="agreement-link">《隐私政策》</a>
              </span>
            </el-checkbox>
          </el-form-item>

          <el-form-item>
            <el-button
              type="primary"
              class="register-btn"
              :loading="loading"
              @click="handleRegister"
              size="large"
            >
              注 册
            </el-button>
          </el-form-item>
        </el-form>

        <!-- 登录链接 -->
        <div class="login-link">
          <span class="link-text">已有账号？</span>
          <a href="/login" class="link-btn">立即登录</a>
        </div>

        <!-- 返回首页 -->
        <div class="back-home">
          <a href="/" class="back-link">← 返回首页</a>
        </div>
      </div>

      <!-- 装饰元素 -->
      <div class="card-decoration">
        <div class="decoration-pattern"></div>
      </div>
    </div>
  </div>
</template>

<script>
import { User, Lock, Message } from '@element-plus/icons-vue'
import { saveAuthData } from '@/api/http'

export default {
  name: 'RegisterView',
  components: {
    User,
    Lock,
    Message
  },
  data() {
    return {
      registerForm: {
        username: '',
        password: '',
        confirmPassword: '',
        email: '',
        captchaToken: '',
        captchaCode: '',
        agreed: false
      },
      captchaImage: '',
      loading: false
    }
  },
  mounted() {
    this.fetchCaptcha()
  },
  methods: {
    async fetchCaptcha() {
      try {
        const res = await this.$axios.get('/user/captcha')
        if (res.data.success) {
          this.registerForm.captchaToken = res.data.uuid
          this.captchaImage = res.data.image
        }
      } catch (_) {
        this.$message.warning('验证码获取失败，请稍后重试')
      }
    },
    async handleRegister() {
      // 表单验证
      if (!this.registerForm.username) {
        this.$message.error('请输入用户名')
        return
      }
      if (!this.registerForm.password) {
        this.$message.error('请输入密码')
        return
      }
      if (!this.registerForm.password.match(/^(?=.*[a-zA-Z])(?=.*\d).{8,32}$/)) {
        this.$message.error('密码需同时包含字母和数字，长度 8-32 位')
        return
      }
      if (this.registerForm.password !== this.registerForm.confirmPassword) {
        this.$message.error('两次输入的密码不一致')
        return
      }
      if (!this.registerForm.email) {
        this.$message.error('请输入邮箱')
        return
      }
      const emailRegex = /^[^\s@]+@[^\s@]+\.[^\s@]+$/
      if (!emailRegex.test(this.registerForm.email)) {
        this.$message.error('请输入有效的邮箱地址')
        return
      }
      if (!this.registerForm.captchaCode || this.registerForm.captchaCode.length !== 4) {
        this.$message.error('请输入 4 位验证码')
        return
      }
      if (!this.registerForm.agreed) {
        this.$message.error('请先阅读并同意《用户服务协议》和《隐私政策》')
        return
      }

      this.loading = true

      try {
        const response = await this.$axios.post('/user/register', {
          username: this.registerForm.username,
          password: this.registerForm.password,
          email: this.registerForm.email,
          captchaToken: this.registerForm.captchaToken,
          captchaCode: this.registerForm.captchaCode
        })

        if (response.data.success) {
          this.$message.success('注册成功，请登录')
          this.$router.push({ path: '/login', query: { username: this.registerForm.username } })
        } else {
          this.fetchCaptcha()
          this.$message.error(response.data.message)
        }
      } catch (error) {
        this.fetchCaptcha()
        this.$message.error(error.response?.data?.message || '注册失败')
      } finally {
        this.loading = false
      }
    }
  }
}
</script>

<style scoped>
.register-page {
  --chinese-red: #C62D2D;
  --chinese-gold: #D4AF37;
  --chinese-black: #1A1A1A;
  --rice-paper: #F5F5F0;
  --porcelain-blue: #2E5A88;
  --jade-green: #7CBAA5;
  --blood-red: #8B0000;
  min-height: 100vh;
  display: flex;
  align-items: center;
  justify-content: center;
  background: linear-gradient(135deg, var(--chinese-black) 0%, #2d2d2d 50%, var(--chinese-black) 100%);
  position: relative;
  overflow: hidden;
}

/* 背景装饰 */
.bg-decoration {
  position: absolute;
  top: 0;
  left: 0;
  right: 0;
  bottom: 0;
  pointer-events: none;
}

.decoration-left {
  position: absolute;
  top: -100px;
  right: -100px;
  width: 400px;
  height: 400px;
  background: radial-gradient(circle, rgba(212, 175, 55, 0.3) 0%, transparent 70%);
  border-radius: 50%;
}

.decoration-right {
  position: absolute;
  bottom: -150px;
  left: -150px;
  width: 500px;
  height: 500px;
  background: radial-gradient(circle, rgba(198, 45, 45, 0.2) 0%, transparent 70%);
  border-radius: 50%;
}

/* 注册容器 */
.register-container {
  display: flex;
  align-items: center;
  gap: 60px;
  padding: 20px;
  position: relative;
  z-index: 1;
}

.register-card {
  width: 420px;
  background: linear-gradient(180deg, rgba(255, 255, 255, 0.98) 0%, rgba(245, 245, 240, 0.98) 100%);
  border-radius: 24px;
  padding: 48px 40px;
  box-shadow: 
    0 25px 80px rgba(0, 0, 0, 0.4),
    0 0 0 1px rgba(212, 175, 55, 0.2),
    inset 0 1px 0 rgba(255, 255, 255, 0.8);
  position: relative;
}

/* 卡片头部 */
.card-header {
  text-align: center;
  margin-bottom: 36px;
}

.header-decoration {
  display: flex;
  align-items: center;
  justify-content: center;
  gap: 16px;
  margin-bottom: 20px;
}

.decoration-line {
  width: 60px;
  height: 2px;
  background: linear-gradient(90deg, transparent, var(--chinese-gold), transparent);
}

.decoration-icon {
  font-size: 36px;
}

.register-title {
  font-size: 26px;
  font-family: 'STKaiti', 'KaiTi', serif;
  color: var(--chinese-red);
  margin: 0 0 8px 0;
  letter-spacing: 4px;
  text-shadow: 1px 1px 2px rgba(0, 0, 0, 0.1);
}

.register-subtitle {
  font-size: 14px;
  color: #888;
  margin: 0;
  letter-spacing: 2px;
}

/* 表单 */
.register-form {
  margin-bottom: 24px;
}

.input-wrapper {
  position: relative;
  width: 100%;
}

.input-icon {
  position: absolute;
  left: 16px;
  top: 50%;
  transform: translateY(-50%);
  z-index: 1;
  font-size: 18px;
  color: var(--chinese-red);
}

.custom-input :deep(.el-input__wrapper) {
  padding: 12px 16px 12px 48px;
  border-radius: 12px;
  border: 2px solid #eee;
  background: white;
  transition: all 0.3s ease;
  box-shadow: none;
}

.custom-input :deep(.el-input__wrapper:hover),
.custom-input :deep(.el-input__wrapper.is-focus) {
  border-color: var(--chinese-gold);
  box-shadow: 0 0 0 3px rgba(212, 175, 55, 0.1);
}

/* 验证码行 */
.captcha-row {
  display: flex;
  align-items: center;
  gap: 10px;
  width: 100%;
}
.captcha-input :deep(.el-input__wrapper) {
  padding: 12px 16px 12px 48px;
  border-radius: 12px;
  border: 2px solid #eee;
  background: white;
  box-shadow: none;
}
.captcha-img {
  height: 44px;
  cursor: pointer;
  border-radius: 8px;
  border: 2px solid #eee;
  transition: border-color 0.2s;
  user-select: none;
}
.captcha-img:hover {
  border-color: var(--chinese-gold);
}

/* 协议勾选 */
.agreement-item {
  margin-bottom: 12px;
}

.agreement-item :deep(.el-form-item__content) {
  line-height: 1.4;
}

.agreement-text {
  font-size: 13px;
  color: #666;
  white-space: normal;
  line-height: 1.6;
}

.agreement-checkbox :deep(.el-checkbox__label) {
  padding-left: 8px;
  line-height: 1.6;
}

.agreement-link {
  color: var(--chinese-red);
  text-decoration: none;
}

.agreement-link:hover {
  text-decoration: underline;
}

/* 注册按钮 */
.register-btn {
  width: 100%;
  height: 52px;
  background: linear-gradient(135deg, var(--chinese-red) 0%, var(--blood-red) 100%);
  border: none;
  border-radius: 12px;
  font-size: 18px;
  font-weight: 500;
  letter-spacing: 8px;
  color: white;
  box-shadow: 0 8px 24px rgba(198, 45, 45, 0.4);
  transition: all 0.3s ease;
}

.register-btn:hover {
  background: linear-gradient(135deg, var(--blood-red) 0%, #6B0000 100%);
  box-shadow: 0 12px 32px rgba(198, 45, 45, 0.5);
  transform: translateY(-2px);
}

.register-btn:active {
  transform: translateY(0);
}

/* 登录链接 */
.login-link {
  text-align: center;
  padding-top: 20px;
  border-top: 1px solid #eee;
}

.link-text {
  color: #888;
  font-size: 14px;
}

.link-btn {
  color: var(--chinese-red);
  font-size: 14px;
  text-decoration: none;
  margin-left: 8px;
  font-weight: 500;
  transition: color 0.3s ease;
}

.link-btn:hover {
  color: var(--blood-red);
  text-decoration: underline;
}

/* 返回首页 */
.back-home {
  text-align: center;
  margin-top: 16px;
}

.back-link {
  color: #888;
  font-size: 13px;
  text-decoration: none;
  transition: color 0.3s ease;
}

.back-link:hover {
  color: var(--chinese-gold);
}

/* 装饰图案 */
.card-decoration {
  display: none;
}

@media (min-width: 1024px) {
  .card-decoration {
    display: block;
    width: 300px;
    height: 400px;
    position: relative;
  }
  
  .decoration-pattern {
    width: 100%;
    height: 100%;
    background: 
      radial-gradient(circle at 80% 30%, rgba(198, 45, 45, 0.3) 0%, transparent 30%),
      radial-gradient(circle at 20% 70%, rgba(212, 175, 55, 0.2) 0%, transparent 30%),
      radial-gradient(circle at 50% 50%, rgba(46, 90, 136, 0.1) 0%, transparent 50%);
    border-radius: 200px;
    border: 2px solid rgba(212, 175, 55, 0.3);
    animation: float 6s ease-in-out infinite;
  }
  
  @keyframes float {
    0%, 100% { transform: translateY(0); }
    50% { transform: translateY(-20px); }
  }
}

/* 响应式 */
@media (max-width: 480px) {
  .register-card {
    width: 100%;
    padding: 32px 24px;
    border-radius: 20px;
  }
  
  .register-title {
    font-size: 24px;
  }
  
  .register-btn {
    height: 48px;
    font-size: 16px;
  }
}
</style>
