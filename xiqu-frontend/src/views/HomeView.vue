<template>
  <div class="home-page">
    <!-- 水墨 Banner -->
    <section class="hero-banner">
      <div class="hero-overlay"></div>
      <div class="hero-content">
        <p class="hero-icon">🎭</p>
        <h1 class="hero-title">戏曲文化交流平台</h1>
        <p class="hero-subtitle">传承经典 · 弘扬国粹 · AI 让戏曲更亲近</p>
        <div class="hero-actions">
          <el-button type="primary" class="xiqu-btn-primary" size="large" @click="$router.push('/operas')">
            探索剧目库
          </el-button>
          <el-button size="large" class="hero-btn-outline" @click="$router.push('/ai-chat')">
            AI 戏曲问答
          </el-button>
        </div>
      </div>
    </section>

    <!-- 分类导航 -->
    <section class="category-section">
      <div class="xiqu-section-header">
        <span class="seal seal-round">种</span>
        <h2>剧种导航</h2>
        <span class="xiqu-section-line"></span>
      </div>
      <div class="category-grid">
        <div
          v-for="cat in categories"
          :key="cat.name"
          class="category-item"
          :style="{ '--cat-color': cat.color }"
          @click="goCategory(cat.name)"
        >
          <span class="cat-icon">{{ cat.icon }}</span>
          <span class="cat-name">{{ cat.name }}</span>
        </div>
      </div>
    </section>

    <!-- AI 推荐 -->
    <section class="recommend-section xiqu-card">
      <div class="xiqu-section-header">
        <span class="seal">荐</span>
        <h2>AI 猜您喜欢</h2>
        <el-button v-if="isLoggedIn" size="small" class="refresh-btn" :loading="loadingRecommend" @click="loadRecommend(true)">换一批</el-button>
        <span class="xiqu-section-line"></span>
      </div>
      <p v-if="recommendReason" class="recommend-reason">{{ recommendReason }}</p>
      <div v-if="!isLoggedIn" class="login-tip">
        <p>登录并设置兴趣后，即可获取个性化 AI 推荐</p>
        <el-button type="primary" class="xiqu-btn-primary" @click="$router.push('/login')">立即登录</el-button>
      </div>
      <div v-else-if="recommendOperas.length" class="opera-row">
        <div
          v-for="opera in recommendOperas.slice(0, 6)"
          :key="'rec-' + opera.id"
          class="opera-mini-card"
          @click="goDetail(opera.id)"
        >
          <img :src="getImage(opera)" :alt="opera.name" />
          <div class="mini-info">
            <h4>{{ opera.name }}</h4>
            <span>{{ opera.category }}</span>
            <!-- 每部剧的推荐理由（可解释推荐） -->
            <p v-if="recommendItemReasons[opera.id]" class="mini-reason">{{ recommendItemReasons[opera.id] }}</p>
            <div class="mini-feedback" @click.stop>
              <button
                class="fb-btn"
                :class="{ active: feedbackGiven[opera.id] === 'like' }"
                title="喜欢这类推荐"
                @click="sendFeedback(opera, 'like')"
              >👍 喜欢</button>
              <button class="fb-btn" title="以后少推荐这类剧目" @click="sendFeedback(opera, 'dislike')">不感兴趣</button>
            </div>
          </div>
        </div>
      </div>
      <div v-else-if="!loadingRecommend" class="login-tip">
        <p>请先设置兴趣标签</p>
        <el-button type="primary" @click="$router.push('/interests')">选择兴趣</el-button>
      </div>
    </section>

    <!-- 热门剧目 -->
    <section class="hot-section">
      <div class="xiqu-section-header">
        <span class="seal">热</span>
        <h2>热门剧目</h2>
        <el-button size="small" link type="primary" @click="$router.push('/operas')">查看更多 →</el-button>
        <span class="xiqu-section-line"></span>
      </div>
      <div class="hot-grid" v-loading="loadingHot">
        <div
          v-for="opera in hotOperas"
          :key="opera.id"
          class="hot-card xiqu-card"
          @click="goDetail(opera.id)"
        >
          <div class="hot-img-wrap">
            <img :src="getImage(opera)" :alt="opera.name" />
            <span class="hot-tag">{{ opera.category }}</span>
          </div>
          <div class="hot-body">
            <h3>{{ opera.name }}</h3>
            <p class="hot-era">{{ opera.era }}</p>
            <p class="hot-views">👁 {{ opera.viewCount || 0 }} 次观看</p>
          </div>
        </div>
      </div>
    </section>

    <footer class="xiqu-footer">
      <p>© 2026 戏曲文化交流平台 | 传承经典 · 弘扬国粹</p>
      <p class="footer-sub">京ICP备xxxxxxxx号（示例）</p>
    </footer>
  </div>
</template>

<script>
import { getOperaImage, CATEGORY_NAV } from '@/utils/operaImages'

export default {
  name: 'HomeView',
  data() {
    return {
      categories: CATEGORY_NAV,
      hotOperas: [],
      recommendOperas: [],
      recommendReason: '',
      // 剧目 ID → 推荐理由
      recommendItemReasons: {},
      // 剧目 ID → 已提交的反馈类型
      feedbackGiven: {},
      loadingHot: false,
      loadingRecommend: false
    }
  },
  computed: {
    isLoggedIn() {
      return !!localStorage.getItem('token')
    }
  },
  mounted() {
    this.loadHotOperas()
    if (this.isLoggedIn) {
      this.loadRecommend()
    }
  },
  methods: {
    getImage(opera) {
      return getOperaImage(opera)
    },
    goCategory(name) {
      this.$router.push({ path: '/operas', query: { category: name } })
    },
    goDetail(id) {
      this.$router.push(`/opera/${id}`)
    },
    async loadHotOperas() {
      this.loadingHot = true
      try {
        const res = await this.$axios.get('/opera/hot', { params: { limit: 8 } })
        if (res.data.success) {
          this.hotOperas = res.data.list || res.data.operas || []
        }
      } catch (e) {
        console.error(e)
      } finally {
        this.loadingHot = false
      }
    },
    /**
     * 加载个性化推荐
     * @param refresh 是否为「换一批」：是则排除当前这一批剧目
     */
    async loadRecommend(refresh = false) {
      this.loadingRecommend = true
      try {
        const params = {}
        if (refresh && this.recommendOperas.length) {
          params.exclude = this.recommendOperas.map(o => o.id).join(',')
        }
        const res = await this.$axios.get('/recommend/ai', { params })
        if (res.data.success) {
          this.recommendOperas = res.data.operas || []
          this.recommendItemReasons = res.data.reasons || {}
          this.recommendReason = res.data.reason || ''
          this.feedbackGiven = {}
          // AI 推荐理由较慢：先展示模板理由，再异步替换，不阻塞首页
          if (res.data.reasonPending && this.recommendOperas.length) {
            this.loadAiReason(this.recommendOperas.map(o => o.id))
          }
        }
      } catch (e) {
        console.error(e)
      } finally {
        this.loadingRecommend = false
      }
    },
    async loadAiReason(ids) {
      const key = ids.join(',')
      try {
        const res = await this.$axios.get('/recommend/reason', { params: { ids: key } })
        // 用户可能已经点了「换一批」，只在剧目组合没变时才替换
        const currentKey = this.recommendOperas.map(o => o.id).join(',')
        if (res.data.success && res.data.reason && currentKey === key) {
          this.recommendReason = res.data.reason
        }
      } catch (e) {
        console.error(e)
      }
    },
    async sendFeedback(opera, type) {
      if (this.feedbackGiven[opera.id] === type) return
      try {
        const res = await this.$axios.post('/recommend/feedback', {
          operaId: opera.id,
          feedbackType: type,
          aiResponse: this.recommendItemReasons[opera.id] || this.recommendReason
        })
        if (res.data.success) {
          this.$message.success(res.data.message)
          if (type === 'dislike') {
            this.recommendOperas = this.recommendOperas.filter(o => o.id !== opera.id)
          } else {
            this.feedbackGiven = { ...this.feedbackGiven, [opera.id]: type }
          }
        }
      } catch (e) {
        this.$message.error('反馈提交失败，请稍后再试')
      }
    }
  }
}
</script>

<style scoped>
.home-page {
  min-height: 100vh;
  background: var(--xiqu-bg);
}

.hero-banner {
  position: relative;
  min-height: 420px;
  display: flex;
  align-items: center;
  justify-content: center;
  background:
    linear-gradient(135deg, rgba(26, 26, 26, 0.75) 0%, rgba(198, 45, 45, 0.45) 50%, rgba(26, 26, 26, 0.8) 100%),
    url('/images/home-banner.svg') center/cover no-repeat,
    linear-gradient(160deg, #1A1A1A 0%, #3d1515 40%, #1A1A1A 100%);
  color: #fff;
  text-align: center;
}

.hero-overlay {
  position: absolute;
  inset: 0;
  background: radial-gradient(circle at 30% 40%, rgba(212, 175, 55, 0.12), transparent 55%);
}

.hero-content {
  position: relative;
  z-index: 1;
  padding: 40px 24px;
}

.hero-icon {
  font-size: 56px;
  margin: 0 0 12px;
}

.hero-title {
  font-family: var(--xiqu-font-title);
  font-size: clamp(32px, 5vw, 52px);
  color: var(--xiqu-gold);
  letter-spacing: 10px;
  margin: 0 0 16px;
  text-shadow: 0 4px 20px rgba(0, 0, 0, 0.5);
}

.hero-subtitle {
  font-size: 18px;
  letter-spacing: 6px;
  color: rgba(255, 255, 255, 0.85);
  margin: 0 0 32px;
}

.hero-actions {
  display: flex;
  gap: 16px;
  justify-content: center;
  flex-wrap: wrap;
}

.hero-btn-outline {
  background: transparent !important;
  border: 2px solid var(--xiqu-gold) !important;
  color: var(--xiqu-gold) !important;
  border-radius: 8px !important;
}

.category-section,
.recommend-section,
.hot-section {
  max-width: 1200px;
  margin: 0 auto;
  padding: 40px 24px;
}

.recommend-section {
  padding: 32px;
  margin-top: 0;
}

.category-grid {
  display: grid;
  grid-template-columns: repeat(9, 1fr);
  gap: 16px;
}

.category-item {
  text-align: center;
  padding: 24px 12px;
  background: #fff;
  border-radius: var(--xiqu-card-radius);
  border: 2px solid rgba(198, 45, 45, 0.1);
  cursor: pointer;
  transition: all 0.3s;
}

.category-item:hover {
  transform: translateY(-4px);
  border-color: var(--cat-color, var(--xiqu-red));
  box-shadow: 0 8px 24px rgba(198, 45, 45, 0.12);
}

.cat-icon {
  font-size: 36px;
  display: block;
  margin-bottom: 8px;
}

.cat-name {
  font-family: var(--xiqu-font-title);
  font-size: 16px;
  color: var(--xiqu-black);
}

.recommend-reason {
  color: #666;
  font-size: 14px;
  margin: -12px 0 20px;
  padding: 12px 16px;
  background: rgba(212, 175, 55, 0.08);
  border-left: 3px solid var(--xiqu-gold);
  border-radius: 0 8px 8px 0;
}

.login-tip {
  text-align: center;
  padding: 32px;
  color: #888;
}

.opera-row {
  display: grid;
  grid-template-columns: repeat(auto-fill, minmax(160px, 1fr));
  gap: 16px;
}

.opera-mini-card {
  cursor: pointer;
  border-radius: 10px;
  overflow: hidden;
  border: var(--xiqu-card-border);
  transition: transform 0.25s;
}

.opera-mini-card:hover {
  transform: translateY(-4px);
}

.opera-mini-card img {
  width: 100%;
  height: 180px;
  object-fit: cover;
}

.mini-info {
  padding: 10px 12px;
  background: #fff;
}

.mini-info h4 {
  margin: 0 0 4px;
  font-size: 14px;
  font-family: var(--xiqu-font-title);
  color: var(--xiqu-red);
}

.mini-info span {
  font-size: 12px;
  color: #888;
}

.refresh-btn.el-button {
  background: transparent;
  border: 1px solid var(--xiqu-gold);
  color: #A52424;
  border-radius: 14px;
  padding: 4px 14px;
  font-size: 13px;
  letter-spacing: 1px;
}

.refresh-btn.el-button:hover,
.refresh-btn.el-button:focus {
  background: #FFF4E6;
  border-color: #E8A15A;
  color: #A52424;
}

.mini-reason {
  margin: 6px 0 0;
  font-size: 12px;
  line-height: 1.5;
  color: #A52424;
  display: -webkit-box;
  -webkit-line-clamp: 2;
  -webkit-box-orient: vertical;
  overflow: hidden;
}

.mini-feedback {
  display: flex;
  gap: 6px;
  margin-top: 8px;
}

.fb-btn {
  flex: 1;
  font-size: 11px;
  padding: 3px 0;
  border: 1px solid #E5D9C3;
  border-radius: 10px;
  background: #FFFDF8;
  color: #888;
  cursor: pointer;
  transition: all 0.2s;
}

.fb-btn:hover {
  border-color: var(--xiqu-gold);
  color: #A52424;
}

.fb-btn.active {
  background: #FFF0E0;
  border-color: #E8A15A;
  color: #A52424;
}

.hot-grid {
  display: grid;
  grid-template-columns: repeat(4, 1fr);
  gap: 20px;
}

.hot-card {
  cursor: pointer;
  overflow: hidden;
  transition: transform 0.3s, box-shadow 0.3s;
}

.hot-card:hover {
  transform: translateY(-6px);
  box-shadow: 0 12px 32px rgba(198, 45, 45, 0.15);
}

.hot-img-wrap {
  position: relative;
  height: 200px;
  overflow: hidden;
}

.hot-img-wrap img {
  width: 100%;
  height: 100%;
  object-fit: cover;
}

.hot-tag {
  position: absolute;
  top: 10px;
  left: 10px;
  background: var(--xiqu-red);
  color: var(--xiqu-gold);
  padding: 4px 10px;
  font-size: 12px;
  border-radius: 4px;
  font-weight: 600;
}

.hot-body {
  padding: 14px 16px;
}

.hot-body h3 {
  margin: 0 0 6px;
  font-size: 16px;
  font-family: var(--xiqu-font-title);
  color: var(--xiqu-black);
}

.hot-era {
  margin: 0 0 6px;
  font-size: 13px;
  color: #888;
}

.hot-views {
  margin: 0;
  font-size: 12px;
  color: var(--xiqu-red);
}

.footer-sub {
  margin-top: 8px;
  font-size: 12px;
  opacity: 0.5;
}

@media (max-width: 900px) {
  .category-grid { grid-template-columns: repeat(3, 1fr); }
  .hot-grid { grid-template-columns: repeat(2, 1fr); }
}

@media (max-width: 480px) {
  .category-grid { grid-template-columns: repeat(2, 1fr); }
  .hot-grid { grid-template-columns: 1fr; }
}
</style>
