<template>
  <div class="login-page">
    <!-- 背景装饰 -->
    <div class="bg-decoration">
      <div class="decoration-left"></div>
      <div class="decoration-right"></div>
    </div>

    <!-- 登录卡片 -->
    <div class="login-container">
      <div class="login-card">
        <!-- 标题区域 -->
        <div class="card-header">
          <div class="header-decoration">
            <span class="decoration-line"></span>
            <span class="decoration-icon">🎭</span>
            <span class="decoration-line"></span>
          </div>
          <h1 class="login-title">戏曲文化交流平台</h1>
          <p class="login-subtitle">传承经典 · 弘扬国粹</p>
        </div>

        <!-- 表单区域 -->
        <el-form :model="loginForm" class="login-form" autocomplete="off" @submit.prevent="handleLogin">
          <el-form-item>
            <div class="input-wrapper">
              <el-icon class="input-icon"><User /></el-icon>
              <el-input
                v-model="loginForm.username"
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
                v-model="loginForm.password"
                type="password"
                placeholder="请输入密码"
                size="large"
                class="custom-input"
                autocomplete="off"
                @keyup.enter="handleLogin"
              />
            </div>
          </el-form-item>

          <el-form-item>
            <div class="captcha-row">
              <el-input
                v-model="loginForm.captchaCode"
                placeholder="请输入验证码"
                size="large"
                class="custom-input captcha-input"
                maxlength="4"
                autocomplete="off"
                @keyup.enter="handleLogin"
              />
              <img
                :src="captchaImage"
                class="captcha-img"
                title="点击刷新"
                @click="fetchCaptcha"
              />
            </div>
          </el-form-item>

          <el-form-item>
            <el-checkbox v-model="rememberMe" class="remember-checkbox">
              记住用户名
            </el-checkbox>
          </el-form-item>

          <el-form-item>
            <el-button
              type="primary"
              class="login-btn"
              :loading="loading"
              @click="handleLogin"
              size="large"
            >
              登 录
            </el-button>
          </el-form-item>
        </el-form>

        <!-- 注册链接 -->
        <div class="register-link">
          <span class="link-text">还没有账号？</span>
          <a href="/register" class="link-btn">立即注册</a>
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
import { User, Lock } from '@element-plus/icons-vue'
import { saveAuthData, needsInterestSetup } from '@/api/http'

export default {
  name: 'LoginView',
  components: {
    User,
    Lock
  },
  data() {
    return {
      loginForm: {
        username: '',
        password: '',
        captchaToken: '',
        captchaCode: ''
      },
      captchaImage: '',
      loading: false,
      rememberMe: false
    }
  },
  mounted() {
    // 检查是否已登录
    const token = localStorage.getItem('token')
    if (token) {
      this.$router.push('/')
    }
    // 用户名框保持为空，「记住用户名」默认不勾选（仅用户主动勾选登录成功后才记忆）
    this.loginForm.username = ''
    this.rememberMe = false
    this.fetchCaptcha()
  },
  methods: {
    async fetchCaptcha() {
      try {
        const res = await this.$axios.get('/user/captcha')
        if (res.data.success) {
          this.loginForm.captchaToken = res.data.uuid
          this.captchaImage = res.data.image
        }
      } catch (_) {
        this.$message.warning('验证码获取失败，请稍后重试')
      }
    },
    async handleLogin() {
      if (!this.loginForm.username) {
        this.$message.error('请输入用户名')
        return
      }
      if (!this.loginForm.password) {
        this.$message.error('请输入密码')
        return
      }
      if (!this.loginForm.captchaCode || this.loginForm.captchaCode.length !== 4) {
        this.$message.error('请输入 4 位验证码')
        return
      }

      this.loading = true

      try {
        const response = await this.$axios.post('/user/login', {
          username: this.loginForm.username,
          password: this.loginForm.password,
          captchaToken: this.loginForm.captchaToken,
          captchaCode: this.loginForm.captchaCode
        })

        if (response.data.success) {
          saveAuthData(response.data)

          if (this.rememberMe) {
            localStorage.setItem('rememberedUsername', this.loginForm.username)
          } else {
            localStorage.removeItem('rememberedUsername')
          }

          this.loginForm.password = ''
          this.loginForm.captchaCode = ''
          this.$message.success('登录成功，欢迎回来！')

          // 管理员直接进入管理后台，无需选择兴趣
          const role = response.data.userInfo?.role || response.data.user?.role || ''
          if (role === 'admin') {
            this.$router.push('/admin')
            return
          }

          const redirect = this.$route.query.redirect || '/'
          if (needsInterestSetup(response.data)) {
            this.$router.push({ path: '/interests', query: { setup: '1' } })
          } else {
            this.$router.push(redirect)
          }
        } else {
          this.fetchCaptcha()
          this.$message.error(response.data.message || '登录失败')
        }
      } catch (error) {
        this.fetchCaptcha()
        this.$message.error(error.response?.data?.message || '登录失败，请检查用户名和密码')
      } finally {
        this.loading = false
      }
    }
  }
}
</script>

<style scoped>
.login-page {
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
  left: -100px;
  width: 400px;
  height: 400px;
  background: radial-gradient(circle, rgba(198, 45, 45, 0.3) 0%, transparent 70%);
  border-radius: 50%;
}

.decoration-right {
  position: absolute;
  bottom: -150px;
  right: -150px;
  width: 500px;
  height: 500px;
  background: radial-gradient(circle, rgba(212, 175, 55, 0.2) 0%, transparent 70%);
  border-radius: 50%;
}

/* 登录容器 */
.login-container {
  display: flex;
  align-items: center;
  gap: 60px;
  padding: 20px;
  position: relative;
  z-index: 1;
}

.login-card {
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
  margin-bottom: 40px;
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

.login-title {
  font-size: 28px;
  font-family: 'STKaiti', 'KaiTi', serif;
  color: var(--chinese-red);
  margin: 0 0 8px 0;
  letter-spacing: 4px;
  text-shadow: 1px 1px 2px rgba(0, 0, 0, 0.1);
}

.login-subtitle {
  font-size: 14px;
  color: #888;
  margin: 0;
  letter-spacing: 6px;
}

/* 表单 */
.login-form {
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

.remember-checkbox {
  color: #666;
}

:deep(.el-checkbox__input.is-checked .el-checkbox__inner) {
  background: var(--chinese-red);
  border-color: var(--chinese-red);
}

:deep(.el-checkbox__input.is-checked + .el-checkbox__label) {
  color: var(--chinese-red);
}

/* 登录按钮 */
.login-btn {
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

.login-btn:hover {
  background: linear-gradient(135deg, var(--blood-red) 0%, #6B0000 100%);
  box-shadow: 0 12px 32px rgba(198, 45, 45, 0.5);
  transform: translateY(-2px);
}

.login-btn:active {
  transform: translateY(0);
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

/* 注册链接 */
.register-link {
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
      radial-gradient(circle at 20% 30%, rgba(198, 45, 45, 0.3) 0%, transparent 30%),
      radial-gradient(circle at 80% 70%, rgba(212, 175, 55, 0.2) 0%, transparent 30%),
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
  .login-card {
    width: 100%;
    padding: 32px 24px;
    border-radius: 20px;
  }
  
  .login-title {
    font-size: 24px;
  }
  
  .login-btn {
    height: 48px;
    font-size: 16px;
  }
}
</style>
