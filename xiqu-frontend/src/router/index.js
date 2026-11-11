import { createRouter, createWebHistory } from 'vue-router'
import HomeView from '../views/HomeView.vue'
import LoginView from '../views/LoginView.vue'
import RegisterView from '../views/RegisterView.vue'
import InterestView from '../views/InterestView.vue'
import OperaListView from '../views/OperaListView.vue'
import OperaDetailView from '../views/OperaDetailView.vue'
import CommunityView from '../views/CommunityView.vue'
import PostDetailView from '../views/PostDetailView.vue'
import CreatePostView from '../views/CreatePostView.vue'
import AiChatView from '../views/AiChatView.vue'
import ProfileView from '../views/ProfileView.vue'
import AgreementView from '../views/AgreementView.vue'
import PrivacyView from '../views/PrivacyView.vue'
import AdminLayout from '../views/admin/AdminLayout.vue'
import AdminOverview from '../views/admin/AdminOverview.vue'
import AdminOpera from '../views/admin/AdminOpera.vue'
import AdminUser from '../views/admin/AdminUser.vue'
import AdminPost from '../views/admin/AdminPost.vue'

const router = createRouter({
  history: createWebHistory(import.meta.env.BASE_URL),
  // 返回上一页时恢复浏览位置，新页面回到顶部
  scrollBehavior(to, from, savedPosition) {
    if (savedPosition) {
      return savedPosition
    }
    return { top: 0 }
  },
  routes: [
    {
      path: '/',
      name: 'home',
      component: HomeView
    },
    {
      path: '/login',
      name: 'login',
      component: LoginView
    },
    {
      path: '/register',
      name: 'register',
      component: RegisterView
    },
    {
      path: '/interests',
      name: 'interests',
      component: InterestView,
      meta: { requiresAuth: true }
    },
    {
      path: '/operas',
      name: 'opera-list',
      component: OperaListView
    },
    {
      path: '/opera/:id',
      name: 'opera-detail',
      component: OperaDetailView
    },
    {
      path: '/community',
      name: 'community',
      component: CommunityView,
      meta: { requiresAuth: true }
    },
    {
      path: '/post/:id',
      name: 'post-detail',
      component: PostDetailView
    },
    {
      path: '/post/create',
      redirect: '/profile/posts/create'
    },
    {
      path: '/profile',
      name: 'profile',
      component: ProfileView,
      meta: { requiresAuth: true }
    },
    {
      path: '/profile/posts/create',
      name: 'create-post',
      component: CreatePostView,
      meta: { requiresAuth: true }
    },
    {
      path: '/profile/posts/edit/:id',
      name: 'edit-post',
      component: CreatePostView,
      meta: { requiresAuth: true }
    },
    {
      path: '/ai-chat',
      name: 'ai-chat',
      component: AiChatView,
      meta: { requiresAuth: true }
    },
    {
      path: '/agreement',
      name: 'agreement',
      component: AgreementView
    },
    {
      path: '/privacy',
      name: 'privacy',
      component: PrivacyView
    },
    {
      path: '/admin',
      component: AdminLayout,
      meta: { requiresAuth: true, requiresAdmin: true },
      children: [
        { path: '', redirect: '/admin/overview' },
        { path: 'overview', name: 'admin-overview', component: AdminOverview },
        { path: 'opera', name: 'admin-opera', component: AdminOpera },
        { path: 'user', name: 'admin-user', component: AdminUser },
        { path: 'post', name: 'admin-post', component: AdminPost }
      ]
    }
  ]
})

// 路由守卫：需要登录的页面在 meta.requiresAuth 中标记
router.beforeEach((to, from, next) => {
  const token = localStorage.getItem('token')

  if (to.meta.requiresAuth && !token) {
    next({ path: '/login', query: { redirect: to.fullPath } })
    return
  }

  // 管理后台：仅管理员可进入
  if (to.meta.requiresAdmin) {
    let role = ''
    try {
      role = JSON.parse(localStorage.getItem('userInfo') || '{}').role || ''
    } catch {
      role = ''
    }
    if (role !== 'admin') {
      next('/')
      return
    }
  }

  if ((to.path === '/login' || to.path === '/register') && token) {
    next('/')
    return
  }

  next()
})

export default router
