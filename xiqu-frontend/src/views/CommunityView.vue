<template>
  <div class="community-page">
    <!-- 页面标题 -->
    <div class="page-header">
      <h2 class="page-title">
        <span class="title-decoration">✦</span>
        戏曲社区
        <span class="title-decoration">✦</span>
      </h2>
      <p class="page-subtitle">分享心得，交流感悟</p>
    </div>

    <!-- 主内容区 -->
    <div class="main-content">
      <div class="toolbar">
        <el-button type="primary" class="xiqu-create-btn" @click="goToCreatePost">
          <span class="plus">+</span> 发帖
        </el-button>
        <el-button plain @click="goToMyPosts">我的帖子</el-button>
      </div>

      <!-- 排序和筛选 -->
      <div class="filter-bar">
        <el-radio-group v-model="sortBy" size="large" @change="handleSortChange">
          <el-radio-button label="latest">最新</el-radio-button>
          <el-radio-button label="hot">最热</el-radio-button>
        </el-radio-group>
      </div>

      <!-- 帖子列表 -->
      <div class="post-list" v-loading="loading">
        <el-card 
          v-for="post in posts" 
          :key="post.id" 
          class="post-card"
          shadow="hover"
          @click="goToPostDetail(post.id)"
        >
          <div class="post-decoration">
            <span class="decoration-icon">🎭</span>
          </div>
          <div class="post-content">
            <h3 class="post-title">{{ post.title }}</h3>
            <p class="post-preview">{{ post.content }}</p>
            <div class="post-meta">
              <div class="author-info">
                <el-avatar :size="32" class="author-avatar">
                  {{ post.username?.charAt(0) || '游' }}
                </el-avatar>
                <span class="author-name">{{ post.username || '匿名用户' }}</span>
              </div>
              <div class="post-stats">
                <span class="stat-item">
                  <el-icon><View /></el-icon>
                  {{ post.viewCount || 0 }}
                </span>
                <span class="stat-item">
                  <el-icon><ChatDotRound /></el-icon>
                  {{ post.commentCount || 0 }}
                </span>
                <span class="stat-item time">
                  {{ formatTime(post.createdAt) }}
                </span>
              </div>
            </div>
          </div>
        </el-card>

        <!-- 空状态 -->
        <div v-if="!loading && posts.length === 0" class="empty-state">
          <div class="empty-icon">📜</div>
          <p class="empty-text">暂无帖子，去「我的帖子」发布第一篇吧！</p>
          <el-button type="primary" @click="goToMyPosts">我的帖子</el-button>
        </div>
      </div>

      <!-- 分页 -->
      <div class="pagination-wrapper" v-if="total > pageSize">
        <el-pagination
          v-model:current-page="currentPage"
          :page-size="pageSize"
          :total="total"
          layout="prev, pager, next"
          background
          @current-change="handlePageChange"
        />
      </div>
    </div>

    <!-- 底部 -->
    <footer class="footer">
      <div class="footer-decoration"></div>
      <p class="footer-text">© 2024 戏曲文化交流平台 | 传承经典 · 弘扬国粹</p>
    </footer>
  </div>
</template>

<script>
import { View, ChatDotRound } from '@element-plus/icons-vue'

export default {
  name: 'CommunityView',
  components: {
    View,
    ChatDotRound
  },
  data() {
    return {
      posts: [],
      loading: false,
      currentPage: 1,
      pageSize: 10,
      total: 0,
      sortBy: 'latest'
    }
  },
  mounted() {
    this.loadPosts()
  },
  methods: {
    async loadPosts() {
      this.loading = true
      try {
        const params = {
          page: this.currentPage,
          size: this.pageSize
        }
        if (this.sortBy === 'hot') {
          params.sort = 'hot'
        }

        const response = await this.$axios.get('/post/list', { params })
        
        if (response.data.success) {
          this.posts = response.data.list || response.data.posts || []
          this.total = response.data.total || 0
        }
      } catch (error) {
        console.error('加载帖子列表失败:', error)
        this.posts = this.getOperaFallbackPosts()
        this.total = this.posts.length
      } finally {
        this.loading = false
      }
    },
    handleSortChange() {
      this.currentPage = 1
      this.loadPosts()
    },
    handlePageChange(page) {
      this.currentPage = page
      this.loadPosts()
      window.scrollTo({ top: 0, behavior: 'smooth' })
    },
    goToMyPosts() {
      this.$router.push({ path: '/profile', query: { tab: 'posts' } })
    },
    goToCreatePost() {
      const token = localStorage.getItem('token')
      if (!token) {
        this.$message.warning('请先登录')
        this.$router.push('/login')
        return
      }
      this.$router.push('/profile/posts/create')
    },
    getOperaFallbackPosts() {
      return [
        {
          id: 1,
          title: '京剧《贵妃醉酒》舞台赏析',
          content: '梅兰芳先生的《贵妃醉酒》将旦角的身段与唱腔融为一体。百花亭中，杨玉环举杯独饮，醉态婀娜，水袖翻飞间尽显盛唐风华。「海岛冰轮初转腾」一句，把贵妃的孤寂与傲骨唱得入木三分。',
          username: 'shary',
          viewCount: 286,
          commentCount: 15,
          createdAt: new Date(Date.now() - 3600000).toISOString()
        },
        {
          id: 2,
          title: '昆曲《牡丹亭》水磨腔韵味',
          content: '昆曲被誉为「百戏之祖」，《牡丹亭》更是经典中的经典。杜丽娘「游园惊梦」一折，水磨腔婉转细腻，似行云流水。汤显祖笔下「情不知所起，一往而深」，在昆曲的唱念做打中得到了最完美的诠释。',
          username: '昆曲知音',
          viewCount: 412,
          commentCount: 22,
          createdAt: new Date(Date.now() - 86400000).toISOString()
        },
        {
          id: 3,
          title: '黄梅戏《天仙配》经典唱段分享',
          content: '「树上的鸟儿成双对，绿水青山带笑颜」——这句唱词陪伴了几代人的成长。董永与七仙女的故事，用黄梅戏清新质朴的唱腔娓娓道来，既有民间生活的烟火气，又饱含对美好爱情的向往。',
          username: '黄梅戏迷',
          viewCount: 356,
          commentCount: 19,
          createdAt: new Date(Date.now() - 172800000).toISOString()
        },
        {
          id: 4,
          title: '豫剧《花木兰》行当与武戏观赏',
          content: '豫剧《花木兰》中「刘大哥讲话理太偏」一段脍炙人口。花木兰女扮男装、代父从军，唱念做打兼具。豫剧唱腔高亢激昂，武戏干净利落，充分展现了中原戏曲的豪迈气概与巾帼风采。',
          username: '中原戏韵',
          viewCount: 198,
          commentCount: 11,
          createdAt: new Date(Date.now() - 259200000).toISOString()
        },
        {
          id: 5,
          title: '初学戏曲：认识生旦净丑四大行当',
          content: '戏曲行当分为生、旦、净、丑。生行多为男性角色，旦行扮演女性，净行脸谱鲜明、性格豪放，丑行诙谐幽默。入门时不妨从《贵妃醉酒》《三岔口》等经典折子戏开始，逐步感受各剧种的独特魅力。',
          username: '梨园新手',
          viewCount: 523,
          commentCount: 28,
          createdAt: new Date(Date.now() - 345600000).toISOString()
        }
      ]
    },
    goToPostDetail(id) {
      this.$router.push(`/post/${id}`)
    },
    formatTime(time) {
      if (!time) return ''
      const date = new Date(time)
      const now = new Date()
      const diff = now - date
      const days = Math.floor(diff / (1000 * 60 * 60 * 24))
      
      if (days === 0) {
        const hours = Math.floor(diff / (1000 * 60 * 60))
        if (hours === 0) {
          const minutes = Math.floor(diff / (1000 * 60))
          return minutes + '分钟前'
        }
        return hours + '小时前'
      } else if (days === 1) {
        return '昨天'
      } else if (days < 7) {
        return days + '天前'
      } else {
        return date.toLocaleDateString('zh-CN')
      }
    }
  }
}
</script>

<style scoped>
.community-page {
  --chinese-red: #C62D2D;
  --chinese-gold: #D4AF37;
  --chinese-black: #1A1A1A;
  --rice-paper: #F5F5F0;
  --porcelain-blue: #2E5A88;
  --jade-green: #7CBAA5;
  --blood-red: #8B0000;
  min-height: 100vh;
  background: var(--rice-paper);
}

/* ===== 页面标题 ===== */
.page-header {
  text-align: center;
  padding: 48px 20px 32px;
  background: linear-gradient(135deg, var(--chinese-black) 0%, #333 100%);
}

.page-title {
  font-size: 42px;
  color: var(--chinese-gold);
  font-family: 'STKaiti', 'KaiTi', serif;
  margin: 0 0 12px 0;
  letter-spacing: 8px;
}

.title-decoration {
  color: var(--chinese-red);
  margin: 0 16px;
}

.page-subtitle {
  font-size: 16px;
  color: rgba(255, 255, 255, 0.7);
  margin: 0;
  letter-spacing: 4px;
}

/* ===== 主内容区 ===== */
.main-content {
  max-width: 900px;
  margin: 0 auto;
  padding: 32px 24px;
}

/* 工具栏 */
.toolbar {
  margin-bottom: 24px;
  display: flex;
  justify-content: space-between;
  align-items: center;
  gap: 12px;
}

/* 排序栏 */
.filter-bar {
  margin-bottom: 24px;
}

:deep(.el-radio-button__inner) {
  border-radius: 20px;
  margin: 0 4px;
  border: 2px solid #eee;
}

:deep(.el-radio-button__original-radio:checked + .el-radio-button__inner) {
  background: var(--chinese-red);
  border-color: var(--chinese-red);
}

/* 帖子列表 */
.post-list {
  display: flex;
  flex-direction: column;
  gap: 20px;
}

.post-card {
  cursor: pointer;
  transition: all 0.4s ease;
  border: none;
  border-radius: 16px;
  overflow: hidden;
  background: white;
  display: flex;
  align-items: stretch;
}

.post-card:hover {
  transform: translateX(8px);
  box-shadow: 0 12px 40px rgba(198, 45, 45, 0.15);
}

.post-decoration {
  width: 60px;
  background: linear-gradient(135deg, var(--chinese-red), var(--blood-red));
  display: flex;
  align-items: center;
  justify-content: center;
  flex-shrink: 0;
}

.decoration-icon {
  font-size: 28px;
}

.post-content {
  flex: 1;
  padding: 20px 24px;
}

.post-title {
  font-size: 20px;
  color: var(--chinese-black);
  font-family: 'STKaiti', 'KaiTi', serif;
  margin: 0 0 10px 0;
  letter-spacing: 1px;
}

.post-preview {
  font-size: 14px;
  color: #666;
  line-height: 1.6;
  margin: 0 0 16px 0;
  display: -webkit-box;
  -webkit-line-clamp: 2;
  -webkit-box-orient: vertical;
  overflow: hidden;
}

.post-meta {
  display: flex;
  justify-content: space-between;
  align-items: center;
}

.author-info {
  display: flex;
  align-items: center;
  gap: 10px;
}

.author-avatar {
  background: linear-gradient(135deg, var(--porcelain-blue), var(--jade-green));
  color: white;
  font-size: 14px;
}

.author-name {
  font-size: 14px;
  color: #666;
}

.post-stats {
  display: flex;
  gap: 16px;
  align-items: center;
}

.stat-item {
  display: flex;
  align-items: center;
  gap: 4px;
  font-size: 13px;
  color: #888;
}

.stat-item.time {
  color: #aaa;
}

/* 空状态 */
.empty-state {
  text-align: center;
  padding: 80px 20px;
}

.empty-icon {
  font-size: 80px;
  margin-bottom: 24px;
}

.empty-text {
  font-size: 18px;
  color: #666;
  margin-bottom: 24px;
}

/* 分页 */
.pagination-wrapper {
  display: flex;
  justify-content: center;
  padding: 32px;
}

:deep(.el-pagination.is-background .el-pager li) {
  border-radius: 20px;
  margin: 0 4px;
}

:deep(.el-pagination.is-background .el-pager li.is-active) {
  background: linear-gradient(135deg, var(--chinese-red), var(--blood-red));
}

/* 底部 */
.footer {
  background: linear-gradient(135deg, var(--chinese-black) 0%, #2a2a2a 100%);
  padding: 40px 20px;
  text-align: center;
}

.footer-decoration {
  width: 100px;
  height: 2px;
  background: linear-gradient(90deg, transparent, var(--chinese-gold), transparent);
  margin: 0 auto 20px;
}

.footer-text {
  color: rgba(255, 255, 255, 0.7);
  font-size: 14px;
  letter-spacing: 2px;
  margin: 0;
}

/* 响应式 */
@media (max-width: 768px) {
  .page-title {
    font-size: 28px;
    letter-spacing: 4px;
  }
  
  .post-card {
    flex-direction: column;
  }
  
  .post-decoration {
    width: 100%;
    height: 40px;
  }
  
  .post-meta {
    flex-direction: column;
    gap: 12px;
    align-items: flex-start;
  }
}
</style>
