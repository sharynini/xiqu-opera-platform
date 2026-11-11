<template>
  <div class="opera-list-page">
    <!-- 页面标题 -->
    <div class="page-header">
      <h2 class="page-title">
        <span class="title-decoration">✦</span>
        剧目库
        <span class="title-decoration">✦</span>
      </h2>
      <p class="page-subtitle">传承经典，品味国粹</p>
    </div>

    <!-- 筛选区域 -->
    <div class="filter-section">
      <div class="filter-categories">
        <span class="filter-label">剧种：</span>
        <el-radio-group v-model="selectedCategory" size="large">
          <el-radio-button label="">全部</el-radio-button>
          <el-radio-button label="京剧">京剧</el-radio-button>
          <el-radio-button label="昆曲">昆曲</el-radio-button>
          <el-radio-button label="越剧">越剧</el-radio-button>
          <el-radio-button label="黄梅戏">黄梅戏</el-radio-button>
          <el-radio-button label="豫剧">豫剧</el-radio-button>
          <el-radio-button label="川剧">川剧</el-radio-button>
          <el-radio-button label="晋剧">晋剧</el-radio-button>
          <el-radio-button label="秦腔">秦腔</el-radio-button>
          <el-radio-button label="粤剧">粤剧</el-radio-button>
          <el-radio-button label="评剧">评剧</el-radio-button>
        </el-radio-group>
      </div>
      <div class="filter-actions">
        <el-input
          v-model="searchKeyword"
          placeholder="搜索剧目名称..."
          class="search-input"
          clearable
          @clear="handleSearch"
        >
          <template #prefix>
            <el-icon><Search /></el-icon>
          </template>
        </el-input>
        <el-button type="primary" class="search-btn" @click="handleSearch">
          搜索
        </el-button>
      </div>
    </div>

    <!-- 剧目列表 -->
    <div class="opera-grid" v-loading="loading">
      <el-card
        v-for="opera in operas"
        :key="opera.id"
        class="opera-card"
        shadow="hover"
        @click="goToDetail(opera.id)"
      >
        <div class="card-image-wrapper">
          <img :src="getImage(opera)" :alt="opera.name" class="card-image" />
          <div class="card-overlay">
            <span class="view-detail">查看详情</span>
          </div>
          <div class="card-category">{{ opera.category }}</div>
        </div>
        <div class="card-content">
          <h3 class="card-title">{{ opera.name }}</h3>
          <div class="card-meta">
            <span class="meta-item">
              <el-icon><Timer /></el-icon>
              {{ opera.era }}
            </span>
            <span class="meta-item">
              <el-icon><View /></el-icon>
              {{ opera.viewCount || 0 }}
            </span>
          </div>
          <p class="card-synopsis">{{ opera.synopsis }}</p>
        </div>
      </el-card>

      <!-- 空状态 -->
      <div v-if="!loading && operas.length === 0" class="empty-state">
        <div class="empty-icon">🎭</div>
        <p class="empty-text">暂无剧目数据</p>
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

    <!-- 底部 -->
    <footer class="footer">
      <div class="footer-decoration"></div>
      <p class="footer-text">© 2024 戏曲文化交流平台 | 传承经典 · 弘扬国粹</p>
    </footer>
  </div>
</template>

<script>
import { Search, Timer, View } from '@element-plus/icons-vue'
import { getOperaImage } from '@/utils/operaImages'

export default {
  name: 'OperaListView',
  components: {
    Search,
    Timer,
    View
  },
  data() {
    return {
      operas: [],
      loading: false,
      currentPage: 1,
      pageSize: 12,
      total: 0,
      selectedCategory: '',
      searchKeyword: '',
      defaultImage: 'data:image/svg+xml;base64,PHN2ZyB3aWR0aD0iMjAwIiBoZWlnaHQ9IjE1MCIgeG1sbnM9Imh0dHA6Ly93d3cudzMub3JnLzIwMDAvc3ZnIj48cmVjdCB3aWR0aD0iMjAwIiBoZWlnaHQ9IjE1MCIgZmlsbD0iI2Y1ZjVmNSIvPjx0ZXh0IHg9IjEwMCIgeT0iNzUiIGZpbGw9IiM5OTkiIHRleHQtYW5jaG9yPSJtaWRkbGUiIGZvbnQtc2l6ZT0iMTQiPk5vIEltYWdlPC90ZXh0Pjwvc3ZnPg=='
    }
  },
  watch: {
    selectedCategory() {
      this.currentPage = 1
      this.loadOperas()
    }
  },
  mounted() {
    if (this.$route.query.category) {
      this.selectedCategory = this.$route.query.category
    }
    this.loadOperas()
  },
  methods: {
    getImage(opera) {
      return getOperaImage(opera)
    },
    async loadOperas() {
      this.loading = true
      try {
        const params = {
          page: this.currentPage,
          size: this.pageSize
        }
        if (this.selectedCategory) {
          params.category = this.selectedCategory
        }
        if (this.searchKeyword) {
          params.keyword = this.searchKeyword
        }

        const response = await this.$axios.get('/opera/list', { params })

        if (response.data.success) {
          this.operas = response.data.list || response.data.operas || []
          this.total = response.data.total || 0
        }
        this.restoreScrollPosition()
      } catch (error) {
        console.error('加载剧目列表失败:', error)
        // 使用示例数据
        this.operas = [
          { id: 1, name: '霸王别姬', category: '京剧', era: '民国', synopsis: '楚汉相争，西楚霸王项羽被汉军围困于垓下。虞姬为不拖累霸王突围，拔剑自刎，展现英雄末路与忠贞爱情。', viewCount: 156 },
          { id: 2, name: '贵妃醉酒', category: '京剧', era: '唐代', synopsis: '杨贵妃在百花亭设宴，因唐明皇未至而独自饮酒，醉后翩翩起舞，展现梅派旦角艺术的巅峰之作。', viewCount: 89 },
          { id: 3, name: '牡丹亭', category: '昆曲', era: '明代', synopsis: '杜丽娘梦中与柳梦梅相恋，醒后相思成疾，最终还魂复生，被誉为「百戏之祖」昆曲的代表作。', viewCount: 234 },
          { id: 4, name: '天仙配', category: '黄梅戏', era: '民间传说', synopsis: '七仙女下凡与孝子董永结为夫妻，「树上的鸟儿成双对」成为黄梅戏走向全国的经典名片。', viewCount: 312 },
          { id: 5, name: '女驸马', category: '黄梅戏', era: '民间传说', synopsis: '冯素珍女扮男装进京赶考中状元，被招为驸马，以诙谐幽默展现女性智慧与勇气。', viewCount: 267 },
          { id: 6, name: '梁山伯与祝英台', category: '越剧', era: '民间传说', synopsis: '祝英台与梁山伯三载同窗情深，最终投坟化蝶，被誉为「东方的罗密欧与朱丽叶」。', viewCount: 423 },
          { id: 7, name: '红楼梦', category: '越剧', era: '清代', synopsis: '以贾宝玉、林黛玉的爱情为主线，展现贾府由盛转衰，越剧版以细腻唱腔动人心魄。', viewCount: 356 },
          { id: 8, name: '花木兰', category: '豫剧', era: '南北朝', synopsis: '花木兰女扮男装替父从军，征战十二载，「刘大哥讲话理太偏」唱出巾帼不让须眉。', viewCount: 189 },
          { id: 9, name: '穆桂英挂帅', category: '豫剧', era: '宋代', synopsis: '五十三岁的穆桂英挂帅出征，大破天门阵，展现杨家将世代忠勇与巾帼风范。', viewCount: 178 },
          { id: 10, name: '变脸', category: '川剧', era: '清代', synopsis: '川剧名角梁素兰救下孤儿狗娃，变脸绝技辨忠奸惩恶人，是川剧最具特色的代表剧目。', viewCount: 145 }
        ]
        this.total = 10
      } finally {
        this.loading = false
      }
    },
    handleSearch() {
      this.currentPage = 1
      this.loadOperas()
    },
    handlePageChange(page) {
      this.currentPage = page
      this.loadOperas()
      window.scrollTo({ top: 0, behavior: 'smooth' })
    },
    goToDetail(id) {
      // 记录当前滚动位置，详情页返回时恢复
      sessionStorage.setItem('operaListScrollY', String(window.scrollY))
      this.$router.push(`/opera/${id}`)
    },
    restoreScrollPosition() {
      const saved = sessionStorage.getItem('operaListScrollY')
      if (!saved) return
      sessionStorage.removeItem('operaListScrollY')
      const y = Number(saved)
      // 等待列表渲染与图片占位完成后再恢复位置
      this.$nextTick(() => {
        setTimeout(() => window.scrollTo({ top: y }), 50)
      })
    }
  }
}
</script>

<style scoped>
.opera-list-page {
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

/* ===== 筛选区域 ===== */
.filter-section {
  max-width: 1200px;
  margin: 0 auto;
  padding: 24px;
  background: white;
  border-radius: 16px;
  box-shadow: 0 8px 32px rgba(0, 0, 0, 0.08);
  margin-top: -20px;
  position: relative;
  z-index: 10;
}

.filter-categories {
  margin-bottom: 20px;
}

.filter-label {
  font-size: 16px;
  color: var(--chinese-black);
  font-weight: 500;
  margin-right: 12px;
}

:deep(.el-radio-button__inner) {
  border-radius: 20px;
  margin: 0 4px;
  border: 2px solid #eee;
}

:deep(.el-radio-button__original-radio:checked + .el-radio-button__inner) {
  background: linear-gradient(135deg, var(--chinese-red), var(--blood-red));
  border-color: var(--chinese-red);
  box-shadow: 0 4px 12px rgba(198, 45, 45, 0.3);
}

.filter-actions {
  display: flex;
  gap: 12px;
}

.search-input {
  flex: 1;
  max-width: 300px;
}

:deep(.search-input .el-input__wrapper) {
  border-radius: 24px;
  padding: 8px 16px;
}

.search-btn {
  background: linear-gradient(135deg, var(--chinese-red), var(--blood-red));
  border: none;
  padding: 12px 28px;
  border-radius: 24px;
}

.search-btn:hover {
  background: linear-gradient(135deg, var(--blood-red), #6B0000);
}

/* ===== 剧目列表 ===== */
.opera-grid {
  max-width: 1200px;
  margin: 32px auto;
  padding: 0 24px;
  display: grid;
  grid-template-columns: repeat(auto-fill, minmax(260px, 1fr));
  gap: 28px;
}

.opera-card {
  cursor: pointer;
  transition: all 0.35s ease;
  border: 2px solid rgba(198, 45, 45, 0.12);
  border-radius: 12px;
  overflow: hidden;
  background: white;
}

.opera-card:hover {
  transform: translateY(-4px);
  box-shadow: 0 12px 32px rgba(198, 45, 45, 0.18);
  border-color: rgba(198, 45, 45, 0.35);
}

.card-image-wrapper {
  position: relative;
  width: 100%;
  height: 180px;
  overflow: hidden;
}

.card-image {
  width: 100%;
  height: 100%;
  object-fit: cover;
  transition: transform 0.5s ease;
}

.opera-card:hover .card-image {
  transform: scale(1.1);
}

.card-overlay {
  position: absolute;
  top: 0;
  left: 0;
  right: 0;
  bottom: 0;
  background: rgba(0, 0, 0, 0.5);
  display: flex;
  align-items: center;
  justify-content: center;
  opacity: 0;
  transition: opacity 0.3s ease;
}

.opera-card:hover .card-overlay {
  opacity: 1;
}

.view-detail {
  color: white;
  font-size: 16px;
  padding: 10px 24px;
  border: 2px solid white;
  border-radius: 24px;
  transition: all 0.3s ease;
}

.view-detail:hover {
  background: white;
  color: var(--chinese-red);
}

.card-category {
  position: absolute;
  top: 0;
  left: 0;
  background: linear-gradient(135deg, var(--chinese-red), var(--blood-red));
  color: var(--chinese-gold);
  padding: 6px 14px;
  font-size: 13px;
  font-weight: 600;
  border-radius: 0 0 8px 0;
  z-index: 2;
}

.card-content {
  padding: 20px;
}

.card-title {
  font-size: 20px;
  color: var(--chinese-black);
  font-family: 'STKaiti', 'KaiTi', serif;
  margin: 0 0 10px 0;
  letter-spacing: 2px;
}

.card-meta {
  display: flex;
  gap: 16px;
  margin-bottom: 12px;
}

.meta-item {
  display: flex;
  align-items: center;
  gap: 4px;
  font-size: 13px;
  color: #888;
}

.card-synopsis {
  font-size: 14px;
  color: #666;
  line-height: 1.6;
  margin: 0;
  display: -webkit-box;
  -webkit-line-clamp: 2;
  -webkit-box-orient: vertical;
  overflow: hidden;
}

/* ===== 空状态 ===== */
.empty-state {
  grid-column: 1 / -1;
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
}

/* ===== 分页 ===== */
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

/* ===== 底部 ===== */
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

/* ===== 响应式 ===== */
@media (max-width: 768px) {
  .page-title {
    font-size: 28px;
    letter-spacing: 4px;
  }
  
  .filter-section {
    margin: 0 16px;
  }
  
  .filter-categories :deep(.el-radio-button__inner) {
    padding: 8px 12px;
    font-size: 13px;
  }
  
  .opera-grid {
    grid-template-columns: repeat(2, 1fr);
    gap: 16px;
    padding: 0 16px;
  }
  
  .card-image-wrapper {
    height: 120px;
  }
  
  .card-content {
    padding: 12px;
  }
  
  .card-title {
    font-size: 16px;
  }
}
</style>
