<template>
  <div class="admin-page">
    <aside class="admin-sidebar">
      <div class="sidebar-brand">
        <span class="brand-icon">🎭</span>
        <span class="brand-text">管理后台</span>
      </div>
      <el-menu
        :default-active="$route.path"
        class="admin-menu"
        background-color="#1A1A1A"
        text-color="rgba(255,255,255,0.75)"
        active-text-color="#D4AF37"
        router
      >
        <el-menu-item index="/admin/overview">
          <el-icon><DataAnalysis /></el-icon>
          <span>数据概览</span>
        </el-menu-item>
        <el-menu-item index="/admin/opera">
          <el-icon><Film /></el-icon>
          <span>剧目管理</span>
        </el-menu-item>
        <el-menu-item index="/admin/user">
          <el-icon><User /></el-icon>
          <span>用户管理</span>
        </el-menu-item>
        <el-menu-item index="/admin/post">
          <el-icon><ChatDotRound /></el-icon>
          <span>帖子管理</span>
        </el-menu-item>
      </el-menu>
      <div class="sidebar-footer">
        <el-button text class="back-btn" @click="$router.push('/')">← 返回前台</el-button>
      </div>
    </aside>

    <main class="admin-main">
      <router-view />
    </main>
  </div>
</template>

<script>
import { Film, User, ChatDotRound, DataAnalysis } from '@element-plus/icons-vue'

export default {
  name: 'AdminLayout',
  components: { Film, User, ChatDotRound, DataAnalysis }
}
</script>

<style scoped>
.admin-page {
  display: flex;
  min-height: 100vh;
  background: #F5F5F0;
}

.admin-sidebar {
  width: 220px;
  flex-shrink: 0;
  background: #1A1A1A;
  display: flex;
  flex-direction: column;
}

.sidebar-brand {
  display: flex;
  align-items: center;
  gap: 10px;
  padding: 22px 20px;
  border-bottom: 1px solid rgba(212, 175, 55, 0.25);
}

.brand-icon {
  font-size: 22px;
}

.brand-text {
  color: var(--xiqu-gold, #D4AF37);
  font-size: 17px;
  font-family: 'STKaiti', 'KaiTi', serif;
  letter-spacing: 3px;
}

.admin-menu {
  flex: 1;
  border-right: none;
}

.admin-menu :deep(.el-menu-item.is-active) {
  background: rgba(212, 175, 55, 0.12);
}

.sidebar-footer {
  padding: 16px 20px;
  border-top: 1px solid rgba(212, 175, 55, 0.2);
}

.back-btn {
  color: rgba(255, 255, 255, 0.6);
  font-size: 13px;
}

.admin-main {
  flex: 1;
  padding: 28px 32px;
  min-width: 0;
}

@media (max-width: 768px) {
  .admin-page { flex-direction: column; }
  .admin-sidebar { width: 100%; }
  .admin-menu { display: flex; }
  .admin-main { padding: 16px; }
}
</style>
