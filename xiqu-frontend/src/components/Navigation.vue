<template>
  <div class="nav-bar">
    <div class="nav-left">
      <h1 class="logo" @click="goHome">戏曲文化交流平台</h1>
    </div>
    <div class="nav-right">
      <button
        v-for="item in menuItems"
        :key="item.path"
        class="nav-link"
        :class="{ active: isActive(item.path) }"
        @click="goTo(item.path)"
      >{{ item.label }}</button>

      <button
        v-if="isAdmin"
        class="nav-link admin-link"
        :class="{ active: isActive('/admin') }"
        @click="goTo('/admin')"
      >管理后台</button>

      <el-dropdown v-if="isLoggedIn" @command="handleCommand">
        <span class="user-info">
          <el-avatar :size="36" :src="avatarUrl" class="user-avatar">
            {{ displayName.charAt(0) }}
          </el-avatar>
          <span class="user-name">{{ displayName }}</span>
          <el-icon><ArrowDown /></el-icon>
        </span>
        <template #dropdown>
          <el-dropdown-menu>
            <el-dropdown-item command="profile">个人中心</el-dropdown-item>
            <el-dropdown-item command="logout" divided>退出登录</el-dropdown-item>
          </el-dropdown-menu>
        </template>
      </el-dropdown>

      <el-button v-else class="login-btn" @click="goTo('/login')">登录</el-button>
    </div>
  </div>
</template>

<script>
import { User, ArrowDown } from '@element-plus/icons-vue'
import { clearAuthData } from '@/api/http'

export default {
  name: 'Navigation',
  components: { User, ArrowDown },
  data() {
    return {
      menuItems: [
        { label: '首页', path: '/' },
        { label: 'AI问答', path: '/ai-chat' },
        { label: '剧目库', path: '/operas' },
        { label: '社区', path: '/community' }
      ]
    }
  },
  computed: {
    isLoggedIn() {
      return !!localStorage.getItem('token')
    },
    isAdmin() {
      try {
        return JSON.parse(localStorage.getItem('userInfo') || '{}').role === 'admin'
      } catch {
        return false
      }
    },
    displayName() {
      const raw = localStorage.getItem('userInfo')
      if (!raw) return '用户'
      try {
        const info = JSON.parse(raw)
        return info.nickname || info.username || '用户'
      } catch {
        return '用户'
      }
    },
    avatarUrl() {
      try {
        return JSON.parse(localStorage.getItem('userInfo') || '{}').avatar || ''
      } catch {
        return ''
      }
    }
  },
  methods: {
    isActive(path) {
      if (path === '/') return this.$route.path === '/'
      return this.$route.path.startsWith(path)
    },
    goHome() {
      if (this.$route.path !== '/') this.$router.push('/')
    },
    goTo(path) {
      this.$router.push(path)
    },
    handleCommand(command) {
      if (command === 'profile') {
        this.$router.push('/profile')
      } else if (command === 'logout') {
        clearAuthData()
        this.$message.success('已退出登录')
        // 整页跳转：localStorage 非响应式，SPA 内路由切换不会重置各组件的登录态缓存
        window.location.href = '/login'
      }
    }
  }
}
</script>

<style scoped>
.nav-bar {
  display: flex;
  justify-content: space-between;
  align-items: center;
  padding: 14px 48px;
  background: linear-gradient(180deg, #1A1A1A 0%, #2d1515 100%);
  box-shadow: 0 4px 20px rgba(0, 0, 0, 0.35);
  position: sticky;
  top: 0;
  z-index: 1000;
}

.logo {
  font-size: 26px;
  margin: 0;
  color: var(--xiqu-gold, #D4AF37);
  font-family: var(--xiqu-font-title, 'KaiTi', serif);
  letter-spacing: 5px;
  cursor: pointer;
  text-shadow: 0 0 20px rgba(212, 175, 55, 0.3);
}

.nav-right {
  display: flex;
  align-items: center;
  gap: 8px;
}

.nav-link {
  background: none;
  border: none;
  color: rgba(255, 255, 255, 0.85);
  font-size: 15px;
  padding: 8px 14px;
  cursor: pointer;
  position: relative;
  font-family: var(--xiqu-font-body, sans-serif);
  transition: color 0.25s;
}

.nav-link::after {
  content: '';
  position: absolute;
  bottom: 2px;
  left: 50%;
  width: 0;
  height: 2px;
  background: var(--xiqu-gold, #D4AF37);
  transition: all 0.3s;
  transform: translateX(-50%);
}

.nav-link:hover,
.nav-link.active {
  color: var(--xiqu-gold, #D4AF37);
}

.nav-link:hover::after,
.nav-link.active::after {
  width: 70%;
}

.admin-link {
  color: var(--xiqu-gold, #D4AF37);
}

.user-info {
  display: flex;
  align-items: center;
  gap: 10px;
  cursor: pointer;
  margin-left: 12px;
  padding: 4px 12px 4px 4px;
  border-radius: 24px;
  border: 2px solid rgba(212, 175, 55, 0.45);
  transition: background 0.25s;
}

.user-info:hover {
  background: rgba(212, 175, 55, 0.12);
}

.user-avatar {
  border: 2px solid var(--xiqu-gold, #D4AF37);
  background: var(--xiqu-red, #C62D2D);
  color: #fff;
  font-family: var(--xiqu-font-title, serif);
}

.user-name {
  color: rgba(255, 255, 255, 0.9);
  font-size: 14px;
  max-width: 80px;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.login-btn {
  margin-left: 12px;
  background: var(--xiqu-gold, #D4AF37) !important;
  color: var(--xiqu-black, #1A1A1A) !important;
  border: none !important;
  font-weight: 600;
  border-radius: 20px !important;
}

@media (max-width: 768px) {
  .nav-bar { padding: 10px 16px; flex-wrap: wrap; gap: 8px; }
  .logo { font-size: 18px; letter-spacing: 2px; }
  .nav-link { padding: 6px 8px; font-size: 13px; }
  .user-name { display: none; }
}
</style>
