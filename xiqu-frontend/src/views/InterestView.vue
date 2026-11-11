<template>
  <div class="interest-page">
    <!-- 背景装饰 -->
    <div class="bg-decoration">
      <div class="bg-pattern"></div>
      <div class="bg-gradient"></div>
    </div>

    <!-- 装饰元素 -->
    <div class="corner-decoration top-left"></div>
    <div class="corner-decoration top-right"></div>
    <div class="corner-decoration bottom-left"></div>
    <div class="corner-decoration bottom-right"></div>

    <!-- 主容器 -->
    <div class="interest-container">
      <div class="interest-card">
        <!-- 标题区域 -->
        <div class="card-header">
          <div class="header-decoration">
            <span class="decoration-line"></span>
            <span class="decoration-icon">🎭</span>
            <span class="decoration-line"></span>
          </div>
          <h1 class="card-title">选择您感兴趣的剧种</h1>
          <p class="card-subtitle">选择后我们将为您推荐更多精彩内容</p>
        </div>

        <!-- 标签选择区域 -->
        <div class="tag-section">
          <div class="tag-grid">
            <el-tag
              v-for="tag in tags"
              :key="tag.name"
              :class="{ active: selectedTags.includes(tag.name) }"
              class="interest-tag"
              @click="toggleTag(tag.name)"
            >
              <span class="tag-icon">{{ tag.icon }}</span>
              <span class="tag-name">{{ tag.name }}</span>
            </el-tag>
          </div>
          <p class="tag-tip">已选择 <span class="selected-count">{{ selectedTags.length }}</span> 个剧种</p>
        </div>

        <!-- 提交按钮 -->
        <div class="button-section">
          <el-button
            type="primary"
            class="submit-btn"
            @click="handleSubmit"
            :disabled="selectedTags.length === 0"
            :loading="loading"
          >
            <span v-if="!loading" class="btn-content">
              <span class="btn-icon">✓</span>
              确认选择
            </span>
            <span v-else class="btn-content">保存中...</span>
          </el-button>
          <el-button class="skip-btn" v-if="!isFirstSetup" @click="skipSelection">
            稍后再说
          </el-button>
        </div>

        <!-- 底部说明 -->
        <div class="card-footer">
          <p class="footer-text">选择兴趣可获得更精准的个性化推荐</p>
        </div>
      </div>
    </div>

    <!-- 底部装饰 -->
    <div class="footer-decoration">
      <span class="footer-text">戏曲文化交流平台</span>
    </div>
  </div>
</template>

<script setup>
import { ref, onMounted } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import axios from '@/api/http'

const router = useRouter()
const route = useRoute()
const isFirstSetup = route.query.setup === '1'

// 可选的剧种标签
const tags = [
  { name: '京剧', icon: '👑' },
  { name: '昆曲', icon: '🌸' },
  { name: '越剧', icon: '💃' },
  { name: '黄梅戏', icon: '🌺' },
  { name: '豫剧', icon: '🎪' },
  { name: '川剧', icon: '🔥' },
  { name: '秦腔', icon: '🏛️' },
  { name: '粤剧', icon: '🌺' },
  { name: '晋剧', icon: '🏮' },
  { name: '评剧', icon: '🎶' }
]

const selectedTags = ref([])
const loading = ref(false)

onMounted(async () => {
  try {
    const response = await axios.get('/user/interests')
    if (response.data.success && response.data.interests) {
      selectedTags.value = response.data.interests
      localStorage.setItem('interests', JSON.stringify(response.data.interests))
    }
  } catch (error) {
    console.error('加载兴趣失败:', error)
  }
})

// 切换标签选择
const toggleTag = (tag) => {
  const index = selectedTags.value.indexOf(tag)
  if (index > -1) {
    selectedTags.value.splice(index, 1)
  } else {
    selectedTags.value.push(tag)
  }
}

// 提交选择
const handleSubmit = async () => {
  if (selectedTags.value.length === 0) {
    ElMessage.warning('请至少选择一个兴趣标签')
    return
  }

  loading.value = true

  try {
    const response = await axios.post('/user/interests', {
      interests: selectedTags.value
    })

    if (response.data.success) {
      const saved = response.data.interests || selectedTags.value
      localStorage.setItem('interests', JSON.stringify(saved))
      localStorage.setItem('interestsConfigured', '1')
      ElMessage.success('兴趣保存成功')
      router.push('/')
    } else {
      ElMessage.error(response.data.message || '保存失败')
    }
  } catch (error) {
    console.error('保存兴趣失败:', error)
    ElMessage.error(error.response?.data?.message || '保存失败，请稍后重试')
  } finally {
    loading.value = false
  }
}

// 跳过选择
const skipSelection = () => {
  router.push('/')
}
</script>

<style scoped>
/* CSS 变量 - 中国风配色 */
/* 颜色变量定义在页面根元素上（scoped 样式中的 :root 不会生效） */
.interest-page {
  --chinese-red: #C62D2D;
  --chinese-red-light: #E8453C;
  --chinese-red-dark: #A52424;
  --chinese-gold: #D4AF37;
  --chinese-gold-light: #E5C76B;
  --chinese-black: #1A1A1A;
  --chinese-white: #F5F5F0;
  --chinese-cream: #FFF9E6;
}

/* 页面布局 */
.interest-page {
  min-height: 100vh;
  display: flex;
  justify-content: center;
  align-items: center;
  position: relative;
  overflow: hidden;
  background: linear-gradient(135deg, var(--chinese-red-dark) 0%, var(--chinese-red) 50%, var(--chinese-red-dark) 100%);
}

/* 背景装饰 */
.bg-decoration {
  position: absolute;
  inset: 0;
  z-index: 0;
}

.bg-pattern {
  position: absolute;
  inset: 0;
  opacity: 0.05;
  background-image: url("data:image/svg+xml,%3Csvg width='60' height='60' viewBox='0 0 60 60' xmlns='http://www.w3.org/2000/svg'%3E%3Cg fill='none' fill-rule='evenodd'%3E%3Cg fill='%23ffffff' fill-opacity='1'%3E%3Cpath d='M36 34v-4h-2v4h-4v2h4v4h2v-4h4v-2h-4zm0-30V0h-2v4h-4v2h4v4h2V6h4V4h-4zM6 34v-4H4v4H0v2h4v4h2v-4h4v-2H6zM6 4V0H4v4H0v2h4v4h2V6h4V4H6z'/%3E%3C/g%3E%3C/g%3E%3C/svg%3E");
}

.bg-gradient {
  position: absolute;
  inset: 0;
  background: radial-gradient(circle at 30% 20%, rgba(212, 175, 55, 0.15) 0%, transparent 50%),
              radial-gradient(circle at 70% 80%, rgba(212, 175, 55, 0.1) 0%, transparent 50%);
}

/* 角落装饰 */
.corner-decoration {
  position: absolute;
  width: 120px;
  height: 120px;
  z-index: 1;
}

.corner-decoration::before,
.corner-decoration::after {
  content: '';
  position: absolute;
  background: var(--chinese-gold);
  opacity: 0.3;
}

.top-left {
  top: 20px;
  left: 20px;
}
.top-left::before {
  top: 0;
  left: 0;
  width: 80px;
  height: 3px;
}
.top-left::after {
  top: 0;
  left: 0;
  width: 3px;
  height: 80px;
}

.top-right {
  top: 20px;
  right: 20px;
}
.top-right::before {
  top: 0;
  right: 0;
  width: 80px;
  height: 3px;
}
.top-right::after {
  top: 0;
  right: 0;
  width: 3px;
  height: 80px;
}

.bottom-left {
  bottom: 20px;
  left: 20px;
}
.bottom-left::before {
  bottom: 0;
  left: 0;
  width: 80px;
  height: 3px;
}
.bottom-left::after {
  bottom: 0;
  left: 0;
  width: 3px;
  height: 80px;
}

.bottom-right {
  bottom: 20px;
  right: 20px;
}
.bottom-right::before {
  bottom: 0;
  right: 0;
  width: 80px;
  height: 3px;
}
.bottom-right::after {
  bottom: 0;
  right: 0;
  width: 3px;
  height: 80px;
}

/* 主容器 */
.interest-container {
  position: relative;
  z-index: 10;
  width: 100%;
  max-width: 560px;
  padding: 20px;
}

.interest-card {
  background: linear-gradient(180deg, rgba(255, 255, 255, 0.98) 0%, rgba(245, 245, 240, 0.98) 100%);
  border-radius: 24px;
  padding: 48px 40px;
  box-shadow: 0 25px 80px rgba(0, 0, 0, 0.4),
              0 0 0 1px rgba(212, 175, 55, 0.2),
              inset 0 1px 0 rgba(255, 255, 255, 0.8);
  backdrop-filter: blur(10px);
}

/* 标题区域 */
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
  background: linear-gradient(90deg, transparent 0%, var(--chinese-gold) 100%);
}

.decoration-line:last-child {
  background: linear-gradient(90deg, var(--chinese-gold) 0%, transparent 100%);
}

.decoration-icon {
  font-size: 32px;
}

.card-title {
  font-family: 'STKaiti', 'KaiTi', '楷体', serif;
  font-size: 32px;
  color: var(--chinese-red);
  margin: 0 0 12px 0;
  letter-spacing: 4px;
  text-shadow: 2px 2px 0 rgba(212, 175, 55, 0.1);
}

.card-subtitle {
  font-size: 15px;
  color: #888;
  margin: 0;
}

/* 标签区域 */
.tag-section {
  margin-bottom: 32px;
}

.tag-grid {
  display: grid;
  grid-template-columns: repeat(4, 1fr);
  gap: 16px;
  margin-bottom: 20px;
}

.interest-tag {
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  padding: 20px 12px;
  border-radius: 16px;
  cursor: pointer;
  transition: all 0.3s ease;
  border: 2px solid #E8E8E8;
  background: #FAFAFA;
  height: auto;
}

.interest-tag:hover {
  border-color: var(--chinese-red);
  background: rgba(198, 45, 45, 0.05);
  transform: translateY(-4px);
  box-shadow: 0 8px 24px rgba(198, 45, 45, 0.15);
}

.interest-tag.active {
  border-color: var(--chinese-red);
  background: linear-gradient(135deg, var(--chinese-red) 0%, var(--chinese-red-dark) 100%);
  color: white;
  transform: translateY(-4px);
  box-shadow: 0 8px 24px rgba(198, 45, 45, 0.3);
}

.tag-icon {
  font-size: 28px;
  margin-bottom: 8px;
  display: block;
}

.tag-name {
  font-size: 14px;
  font-weight: 500;
  display: block;
}

.tag-tip {
  text-align: center;
  font-size: 14px;
  color: #888;
  margin: 0;
}

.selected-count {
  color: var(--chinese-red);
  font-weight: 600;
  font-size: 18px;
}

/* 按钮区域 */
.button-section {
  display: flex;
  flex-direction: column;
  gap: 16px;
}

.submit-btn {
  width: 100%;
  height: 52px;
  background: linear-gradient(135deg, var(--chinese-red) 0%, var(--chinese-red-dark) 100%);
  border: none;
  border-radius: 12px;
  font-size: 18px;
  font-weight: 500;
  letter-spacing: 4px;
  color: white;
  transition: all 0.3s ease;
  box-shadow: 0 8px 24px rgba(198, 45, 45, 0.3);
}

.submit-btn:hover:not(:disabled) {
  background: linear-gradient(135deg, var(--chinese-red-light) 0%, var(--chinese-red) 100%);
  transform: translateY(-2px);
  box-shadow: 0 12px 32px rgba(198, 45, 45, 0.4);
}

.submit-btn:disabled {
  background: #CCC;
  box-shadow: none;
  cursor: not-allowed;
}

.btn-content {
  display: flex;
  align-items: center;
  justify-content: center;
  gap: 8px;
}

.btn-icon {
  font-size: 20px;
}

.skip-btn {
  width: 100%;
  height: 44px;
  background: transparent;
  border: 2px solid #E8E8E8;
  border-radius: 12px;
  font-size: 15px;
  color: #888;
  transition: all 0.3s ease;
}

.skip-btn:hover {
  border-color: var(--chinese-gold);
  color: var(--chinese-gold);
  background: rgba(212, 175, 55, 0.05);
}

/* 底部说明 */
.card-footer {
  margin-top: 24px;
  text-align: center;
}

.footer-text {
  font-size: 12px;
  color: #AAA;
  margin: 0;
}

/* 底部装饰 */
.footer-decoration {
  position: absolute;
  bottom: 30px;
  left: 50%;
  transform: translateX(-50%);
  z-index: 10;
}

.footer-decoration .footer-text {
  font-family: 'STKaiti', serif;
  font-size: 14px;
  color: rgba(255, 255, 255, 0.5);
  letter-spacing: 4px;
}

/* 响应式适配 */
@media (max-width: 600px) {
  .interest-card {
    padding: 36px 24px;
    border-radius: 20px;
  }

  .card-title {
    font-size: 26px;
    letter-spacing: 2px;
  }

  .tag-grid {
    grid-template-columns: repeat(2, 1fr);
    gap: 12px;
  }

  .interest-tag {
    padding: 16px 8px;
  }

  .tag-icon {
    font-size: 24px;
  }

  .submit-btn {
    height: 48px;
    font-size: 16px;
  }

  .corner-decoration {
    width: 80px;
    height: 80px;
  }

  .top-left::before,
  .top-right::before,
  .bottom-left::before,
  .bottom-right::before {
    width: 50px;
  }

  .top-left::after,
  .top-right::after,
  .bottom-left::after,
  .bottom-right::after {
    height: 50px;
  }
}
</style>
