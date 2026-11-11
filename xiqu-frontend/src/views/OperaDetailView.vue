<template>
  <div class="opera-detail-page">
    <!-- 骨架屏 -->
    <div v-if="loading" class="skeleton-wrap">
      <el-skeleton animated>
        <template #template>
          <div class="sk-hero">
            <el-skeleton-item variant="button" style="width: 80px; height: 36px" />
            <el-skeleton-item variant="h1" style="width: 40%; margin: 16px 0" />
          </div>
          <div class="sk-body">
            <el-skeleton-item variant="image" style="width: 360px; height: 480px" />
            <div class="sk-info">
              <el-skeleton-item variant="h3" style="width: 60%" />
              <el-skeleton-item variant="text" style="width: 80%" />
              <el-skeleton-item variant="text" style="width: 70%" />
              <el-skeleton-item variant="text" style="width: 50%" />
            </div>
          </div>
        </template>
      </el-skeleton>
    </div>

    <template v-else-if="opera">
      <!-- 顶部：返回 + 剧目名 -->
      <header class="detail-hero">
        <button class="back-btn" @click="goBack">
          <el-icon><ArrowLeft /></el-icon>
          返回
        </button>
        <h1 class="hero-title">{{ opera.name }}</h1>
        <div class="hero-actions">
          <button
            class="collect-btn"
            :class="{ active: isCollected }"
            @click="toggleCollect"
          >
            <span class="heart">{{ isCollected ? '❤' : '♡' }}</span>
            {{ isCollected ? '已收藏' : '收藏' }}
          </button>
        </div>
      </header>

      <!-- 主体：左右分栏 -->
      <section class="main-panel xiqu-card">
        <div class="poster-side">
          <div class="poster-frame">
            <img :src="operaImage(opera)" :alt="opera.name" />
            <span class="category-ribbon">{{ opera.category }}</span>
          </div>
        </div>
        <div class="info-side">
          <div class="info-tags">
            <span v-if="opera.category" class="tag tag-red">{{ opera.category }}</span>
            <span v-if="opera.era" class="tag tag-gold">{{ opera.era }}</span>
            <span v-if="opera.duration" class="tag">{{ opera.duration }} 分钟</span>
          </div>
          <p v-if="opera.author" class="info-row">
            <span class="label">作者</span>{{ opera.author }}
          </p>
          <p class="info-row">
            <span class="label">浏览</span>{{ opera.viewCount || 0 }} 次
          </p>
          <p class="info-row">
            <span class="label">点赞</span>{{ likeCount }} 次
          </p>
          <el-button
            :type="isLiked ? 'danger' : 'primary'"
            class="xiqu-btn-primary"
            @click="handleLike"
          >
            {{ isLiked ? '❤ 已点赞（再次点击取消）' : '👍 喜欢这个剧目' }}
          </el-button>
        </div>
      </section>

      <!-- 剧情简介 -->
      <section class="content-block xiqu-card">
        <div class="block-header">
          <span class="seal">剧</span>
          <h2>剧情简介</h2>
        </div>
        <template v-if="synopsisParagraphs.length">
          <p v-for="(para, idx) in synopsisParagraphs" :key="idx" class="synopsis-text">{{ para }}</p>
        </template>
        <p v-else class="synopsis-text">暂无剧情简介</p>
        <p v-if="opera.source" class="source-note">资料来源：{{ opera.source }}</p>
      </section>

      <!-- 经典台词 -->
      <section class="content-block xiqu-card">
        <div class="block-header">
          <span class="seal">词</span>
          <h2>经典台词</h2>
        </div>
        <el-empty v-if="classicLineList.length === 0" description="暂无经典台词" />
        <div v-else class="lines-list">
          <blockquote
            v-for="(line, index) in classicLineList"
            :key="index"
            class="line-quote"
            :class="{ liked: likedLines.has(index) }"
          >
            <p class="quote-text">「{{ line }}」</p>
            <button class="line-like-btn" @click="likeLine(index)">
              ❤ {{ lineLikes[index] || 0 }}
            </button>
          </blockquote>
        </div>
      </section>

      <!-- 主要角色 -->
      <section class="content-block xiqu-card">
        <div class="block-header">
          <span class="seal">角</span>
          <h2>主要角色</h2>
        </div>
        <el-empty v-if="characterCards.length === 0" description="暂无角色介绍" />
        <div v-else class="character-grid">
          <div v-for="(char, i) in characterCards" :key="i" class="character-card">
            <div class="char-avatar">{{ char.name.charAt(0) }}</div>
            <h3>{{ char.name }}</h3>
            <p>{{ char.desc }}</p>
          </div>
        </div>
      </section>

      <!-- 同剧种推荐 -->
      <section v-if="relatedOperas.length" class="content-block xiqu-card">
        <div class="block-header">
          <span class="seal">荐</span>
          <h2>同剧种推荐</h2>
        </div>
        <div class="recommend-scroll">
          <div
            v-for="item in relatedOperas"
            :key="item.id"
            class="recommend-card"
            @click="goToOpera(item.id)"
          >
            <img :src="operaImage(item)" :alt="item.name" />
            <p class="rec-name">{{ item.name }}</p>
            <span class="rec-cat">{{ item.category }}</span>
          </div>
        </div>
      </section>
    </template>

    <div v-else class="not-found">
      <div class="fan-loader">🎭</div>
      <h2>剧目不存在</h2>
      <el-button type="primary" class="xiqu-btn-primary" @click="goToOperas">返回剧目库</el-button>
    </div>
  </div>
</template>

<script setup>
import { ref, computed, onMounted, watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ArrowLeft } from '@element-plus/icons-vue'
import axios from '@/api/http'
import { ElMessage } from 'element-plus'
import { getOperaImage } from '@/utils/operaImages'

const route = useRoute()
const router = useRouter()

const opera = ref(null)
const loading = ref(false)
const isCollected = ref(false)
const isLiked = ref(false)
const likeCount = ref(0)
const relatedOperas = ref([])
const lineLikes = ref({})
const likedLines = ref(new Set())

const COLLECT_KEY = 'collectedOperas'

function operaImage(opera) {
  return getOperaImage(opera)
}

// 剧情介绍按换行拆成多个段落，每段首行缩进
const synopsisParagraphs = computed(() =>
  (opera.value?.synopsis || '')
    .split(/\n+/)
    .map(p => p.trim())
    .filter(Boolean)
)

const classicLineList = computed(() => {
  if (!opera.value?.classicLines) return []
  return opera.value.classicLines.split('\n').map((s) => s.trim()).filter(Boolean)
})

const characterCards = computed(() => {
  if (!opera.value?.mainCharacters) return []
  return opera.value.mainCharacters
    .split(/[；;]/)
    .map((part) => {
      const seg = part.trim()
      if (!seg) return null
      const idx = seg.search(/[：:]/)
      if (idx === -1) return { name: seg, desc: '' }
      return {
        name: seg.slice(0, idx).trim(),
        desc: seg.slice(idx + 1).trim()
      }
    })
    .filter(Boolean)
})

function loadLocalState(operaId) {
  const collected = JSON.parse(localStorage.getItem(COLLECT_KEY) || '[]')
  isCollected.value = collected.includes(Number(operaId))
}

// 从服务端加载点赞状态（剧目 + 台词）
async function syncLikeState(operaId) {
  const token = localStorage.getItem('token')
  try {
    if (token) {
      const [operaRes, lineRes] = await Promise.all([
        axios.get('/like/status', { params: { targetType: 'opera', targetId: operaId } }),
        axios.get('/like/status', { params: { targetType: 'line', targetId: operaId } })
      ])
      if (operaRes.data?.success) {
        isLiked.value = !!operaRes.data.data?.liked
        likeCount.value = operaRes.data.data?.likeCount ?? 0
      }
      if (lineRes.data?.success) {
        lineLikes.value = lineRes.data.data?.counts || {}
        likedLines.value = new Set(lineRes.data.data?.likedExtras || [])
      }
    } else {
      // 未登录：仅展示公开点赞数
      const [operaRes, lineRes] = await Promise.all([
        axios.get('/like/count', { params: { targetType: 'opera', targetId: operaId } }),
        axios.get('/like/count', { params: { targetType: 'line', targetId: operaId } })
      ])
      if (operaRes.data?.success) {
        likeCount.value = operaRes.data.data?.likeCount ?? 0
      }
      if (lineRes.data?.success) {
        lineLikes.value = lineRes.data.data?.counts || {}
      }
      isLiked.value = false
      likedLines.value = new Set()
    }
  } catch {
    // 忽略：保留默认状态
  }
}

// 已登录时以服务端收藏状态为准
async function syncCollectState(operaId) {
  const token = localStorage.getItem('token')
  if (!token) return
  try {
    const res = await axios.get('/favorite/check', { params: { operaId } })
    if (res.data?.success) {
      isCollected.value = !!res.data.data?.favorited
    }
  } catch {
    // 忽略：保留本地状态
  }
}

async function loadOperaDetail() {
  loading.value = true
  opera.value = null
  const operaId = route.params.id

  try {
    const res = await axios.get(`/opera/${operaId}`)
    const payload = res.data
    if (payload && typeof payload === 'object' && payload.success) {
      opera.value = payload.data || payload.opera
      if (!opera.value) {
        ElMessage.error('剧目数据格式异常')
        return
      }
      loadLocalState(operaId)
      await Promise.all([
        syncCollectState(Number(operaId)),
        syncLikeState(Number(operaId)),
        loadRecommend(opera.value.category, operaId)
      ])
    } else if (typeof payload === 'string' || payload?.success === undefined) {
      ElMessage.error('接口未连通，请确认后端与 Nginx 代理已配置')
    } else {
      ElMessage.error(payload.message || '剧目不存在')
    }
  } catch (err) {
    const status = err.response?.status
    if (status === 401) {
      ElMessage.warning('请先登录后再查看')
    } else if (!err.response) {
      ElMessage.error('网络或跨域错误，请检查后端 CORS / Nginx 配置')
    } else {
      ElMessage.error('加载剧目详情失败')
    }
  } finally {
    loading.value = false
  }
}

async function loadRecommend(category, excludeId) {
  try {
    const res = await axios.get('/opera/recommend', {
      params: { category, excludeId, limit: 8 }
    })
    if (res.data.success) {
      relatedOperas.value = res.data.list || []
    }
  } catch {
    relatedOperas.value = []
  }
}

async function toggleCollect() {
  const id = Number(route.params.id)
  const token = localStorage.getItem('token')

  // 未登录：沿用本地收藏
  if (!token) {
    let ids = JSON.parse(localStorage.getItem(COLLECT_KEY) || '[]')
    if (isCollected.value) {
      ids = ids.filter((i) => i !== id)
      ElMessage.info('已取消收藏')
    } else {
      ids.push(id)
      ElMessage.success('已收藏（登录后可同步到账号）')
    }
    localStorage.setItem(COLLECT_KEY, JSON.stringify(ids))
    isCollected.value = !isCollected.value
    return
  }

  try {
    const res = await axios.post('/favorite/toggle', null, { params: { operaId: id } })
    if (res.data?.success) {
      isCollected.value = !!res.data.data?.favorited
      ElMessage.success(isCollected.value ? '已收藏' : '已取消收藏')
    } else {
      ElMessage.error(res.data?.message || '操作失败')
    }
  } catch (err) {
    ElMessage.error(err.response?.data?.message || '操作失败，请稍后重试')
  }
}

function requireLogin() {
  const token = localStorage.getItem('token')
  if (!token) {
    ElMessage.warning('请先登录后再点赞')
    router.push('/login')
    return false
  }
  return true
}

async function handleLike() {
  if (!requireLogin()) return
  try {
    const res = await axios.post('/like/toggle', null, {
      params: { targetType: 'opera', targetId: Number(route.params.id) }
    })
    if (res.data?.success) {
      isLiked.value = !!res.data.data?.liked
      likeCount.value = res.data.data?.likeCount ?? likeCount.value
      ElMessage.success(isLiked.value ? '感谢喜欢！' : '已取消点赞')
    } else {
      ElMessage.error(res.data?.message || '操作失败')
    }
  } catch (err) {
    ElMessage.error(err.response?.data?.message || '操作失败，请稍后重试')
  }
}

async function likeLine(index) {
  if (!requireLogin()) return
  try {
    const res = await axios.post('/like/toggle', null, {
      params: { targetType: 'line', targetId: Number(route.params.id), extraId: index }
    })
    if (res.data?.success) {
      const liked = !!res.data.data?.liked
      if (liked) {
        likedLines.value.add(index)
      } else {
        likedLines.value.delete(index)
      }
      lineLikes.value = { ...lineLikes.value, [index]: res.data.data?.likeCount ?? 0 }
      ElMessage.success(liked ? '台词点赞 +1' : '已取消点赞')
    } else {
      ElMessage.error(res.data?.message || '操作失败')
    }
  } catch (err) {
    ElMessage.error(err.response?.data?.message || '操作失败，请稍后重试')
  }
}

const goBack = () => router.back()
const goToOperas = () => router.push('/operas')
const goToOpera = (id) => router.push(`/opera/${id}`)

onMounted(loadOperaDetail)
watch(() => route.params.id, loadOperaDetail)
</script>

<style scoped>
.opera-detail-page {
  min-height: 100vh;
  background: var(--xiqu-bg, #F5F5F0);
  padding-bottom: 48px;
}

.skeleton-wrap {
  max-width: 1100px;
  margin: 0 auto;
  padding: 24px;
}

.sk-body {
  display: flex;
  gap: 32px;
  margin-top: 24px;
}

.sk-info {
  flex: 1;
  display: flex;
  flex-direction: column;
  gap: 12px;
}

.detail-hero {
  max-width: 1100px;
  margin: 0 auto;
  padding: 24px 24px 0;
  display: flex;
  align-items: center;
  gap: 20px;
  flex-wrap: wrap;
}

.back-btn {
  display: inline-flex;
  align-items: center;
  gap: 6px;
  padding: 8px 16px;
  border: 2px solid var(--xiqu-gold, #D4AF37);
  background: transparent;
  color: var(--xiqu-red, #C62D2D);
  border-radius: 8px;
  cursor: pointer;
  font-size: 14px;
  transition: all 0.25s;
}

.back-btn:hover {
  background: var(--xiqu-gold, #D4AF37);
  color: var(--xiqu-black, #1A1A1A);
}

.hero-title {
  flex: 1;
  margin: 0;
  font-family: var(--xiqu-font-title, 'STKaiti', 'KaiTi', serif);
  font-size: clamp(28px, 4vw, 42px);
  color: var(--xiqu-red, #C62D2D);
  letter-spacing: 6px;
  text-shadow: 1px 1px 0 rgba(212, 175, 55, 0.3);
}

.collect-btn {
  display: inline-flex;
  align-items: center;
  gap: 8px;
  padding: 10px 20px;
  border: none;
  border-radius: 24px;
  background: #fff;
  color: #666;
  cursor: pointer;
  box-shadow: 0 4px 12px rgba(0, 0, 0, 0.08);
  transition: all 0.25s;
}

.collect-btn.active {
  background: linear-gradient(135deg, #C62D2D, #8B0000);
  color: #fff;
}

.collect-btn.active .heart {
  animation: pulse 0.4s ease;
}

@keyframes pulse {
  50% { transform: scale(1.3); }
}

.main-panel {
  max-width: 1100px;
  margin: 24px auto;
  padding: 32px;
  display: grid;
  grid-template-columns: 360px 1fr;
  gap: 40px;
}

.poster-frame {
  position: relative;
  border: 3px solid var(--xiqu-gold, #D4AF37);
  border-radius: 12px;
  overflow: hidden;
  box-shadow: 0 12px 40px rgba(198, 45, 45, 0.15);
}

.poster-frame img {
  width: 100%;
  height: 480px;
  object-fit: cover;
  display: block;
}

.category-ribbon {
  position: absolute;
  top: 16px;
  right: -8px;
  background: var(--xiqu-red, #C62D2D);
  color: #fff;
  padding: 6px 20px;
  font-size: 13px;
  box-shadow: 0 2px 8px rgba(0, 0, 0, 0.2);
}

.info-side {
  display: flex;
  flex-direction: column;
  gap: 16px;
}

.info-tags {
  display: flex;
  flex-wrap: wrap;
  gap: 10px;
}

.tag {
  padding: 4px 14px;
  border-radius: 16px;
  font-size: 13px;
  background: #eee;
  color: #555;
}

.tag-red {
  background: rgba(198, 45, 45, 0.12);
  color: var(--xiqu-red, #C62D2D);
  border: 1px solid rgba(198, 45, 45, 0.3);
}

.tag-gold {
  background: rgba(212, 175, 55, 0.15);
  color: #8B6914;
  border: 1px solid rgba(212, 175, 55, 0.4);
}

.info-row {
  margin: 0;
  font-size: 15px;
  color: #444;
}

.info-row .label {
  display: inline-block;
  width: 48px;
  color: var(--xiqu-red, #C62D2D);
  font-weight: 600;
}

.content-block {
  max-width: 1100px;
  margin: 0 auto 24px;
  padding: 28px 32px;
}

.block-header {
  display: flex;
  align-items: center;
  gap: 12px;
  margin-bottom: 20px;
}

.block-header h2 {
  margin: 0;
  font-family: var(--xiqu-font-title, serif);
  font-size: 22px;
  color: var(--xiqu-red, #C62D2D);
  letter-spacing: 4px;
}

.seal {
  width: 36px;
  height: 36px;
  border: 2px solid var(--xiqu-red, #C62D2D);
  border-radius: 4px;
  display: flex;
  align-items: center;
  justify-content: center;
  font-family: var(--xiqu-font-title, serif);
  color: var(--xiqu-red, #C62D2D);
  font-size: 16px;
  transform: rotate(-8deg);
}

.synopsis-text {
  line-height: 2;
  color: #333;
  text-indent: 2em;
  font-size: 15px;
  margin: 0 0 12px;
}

.synopsis-text:last-child {
  margin-bottom: 0;
}

.source-note {
  margin: 16px 0 0;
  padding-top: 10px;
  border-top: 1px dashed #E5D9C3;
  font-size: 12px;
  color: #999;
  text-align: right;
}


.lines-list {
  display: flex;
  flex-direction: column;
  gap: 16px;
}

.line-quote {
  margin: 0;
  padding: 20px 24px;
  background: linear-gradient(135deg, rgba(245, 245, 240, 0.9), #fff);
  border-left: 4px solid var(--xiqu-gold, #D4AF37);
  border-radius: 0 12px 12px 0;
  display: flex;
  justify-content: space-between;
  align-items: center;
  gap: 16px;
  transition: all 0.25s;
}

.line-quote.liked {
  border-left-color: var(--xiqu-red, #C62D2D);
  background: linear-gradient(135deg, rgba(198, 45, 45, 0.06), #fff);
}

.quote-text {
  margin: 0;
  font-family: var(--xiqu-font-title, serif);
  font-size: 17px;
  color: #333;
  flex: 1;
}

.line-like-btn {
  border: none;
  background: transparent;
  color: #999;
  cursor: pointer;
  font-size: 14px;
  white-space: nowrap;
  transition: color 0.2s;
}

.line-quote.liked .line-like-btn {
  color: var(--xiqu-red, #C62D2D);
  font-weight: 600;
}

.character-grid {
  display: grid;
  grid-template-columns: repeat(auto-fill, minmax(160px, 1fr));
  gap: 16px;
}

.character-card {
  text-align: center;
  padding: 20px 12px;
  background: #fff;
  border: 1px solid rgba(198, 45, 45, 0.12);
  border-radius: 12px;
  transition: transform 0.25s, box-shadow 0.25s;
}

.character-card:hover {
  transform: translateY(-4px);
  box-shadow: 0 8px 24px rgba(198, 45, 45, 0.12);
}

.char-avatar {
  width: 56px;
  height: 56px;
  margin: 0 auto 12px;
  border-radius: 50%;
  background: linear-gradient(135deg, var(--xiqu-red, #C62D2D), #8B0000);
  color: var(--xiqu-gold, #D4AF37);
  font-size: 24px;
  font-family: var(--xiqu-font-title, serif);
  display: flex;
  align-items: center;
  justify-content: center;
}

.character-card h3 {
  margin: 0 0 8px;
  font-size: 16px;
  color: var(--xiqu-red, #C62D2D);
}

.character-card p {
  margin: 0;
  font-size: 13px;
  color: #666;
}

.recommend-scroll {
  display: flex;
  gap: 16px;
  overflow-x: auto;
  padding-bottom: 8px;
  scroll-snap-type: x mandatory;
}

.recommend-card {
  flex: 0 0 160px;
  scroll-snap-align: start;
  cursor: pointer;
  text-align: center;
  transition: transform 0.25s;
}

.recommend-card:hover {
  transform: scale(1.04);
}

.recommend-card img {
  width: 160px;
  height: 200px;
  object-fit: cover;
  border-radius: 10px;
  border: 2px solid rgba(212, 175, 55, 0.4);
}

.rec-name {
  margin: 8px 0 4px;
  font-size: 14px;
  font-family: var(--xiqu-font-title, serif);
  color: #333;
}

.rec-cat {
  font-size: 12px;
  color: var(--xiqu-red, #C62D2D);
}

.not-found {
  text-align: center;
  padding: 80px 20px;
}

.fan-loader {
  font-size: 64px;
  animation: fanSpin 2s ease-in-out infinite;
}

@keyframes fanSpin {
  0%, 100% { transform: rotate(-15deg); }
  50% { transform: rotate(15deg); }
}

@media (max-width: 768px) {
  .main-panel {
    grid-template-columns: 1fr;
    padding: 20px;
  }

  .poster-frame img {
    height: 320px;
  }

  .detail-hero {
    flex-direction: column;
    align-items: flex-start;
  }
}
</style>
