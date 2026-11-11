<template>
  <div class="create-post-page">
    <!-- 面包屑导航 -->
    <div class="breadcrumb-wrapper">
      <el-breadcrumb separator="›" class="breadcrumb">
        <el-breadcrumb-item :to="{ path: '/' }">首页</el-breadcrumb-item>
        <el-breadcrumb-item :to="{ path: '/profile', query: { tab: 'posts' } }">我的帖子</el-breadcrumb-item>
        <el-breadcrumb-item>{{ isEditMode ? '编辑帖子' : '发布新帖' }}</el-breadcrumb-item>
      </el-breadcrumb>
    </div>

    <!-- 主内容区域 -->
    <div class="content-wrapper">
      <el-card class="form-card">
        <!-- 标题装饰 -->
        <div class="card-header">
          <div class="header-decoration">
            <span class="decoration-line"></span>
            <span class="decoration-icon">📜</span>
            <span class="decoration-line"></span>
          </div>
          <h2 class="card-title">{{ isEditMode ? '编辑帖子' : '发布新帖' }}</h2>
          <p class="card-subtitle">{{ isEditMode ? '修改您的帖子内容' : '分享您的戏曲见解，与同好交流' }}</p>
        </div>

        <el-form 
          :model="form" 
          :rules="rules" 
          ref="formRef" 
          label-position="top"
          class="post-form"
        >
          <!-- 标题输入 -->
          <el-form-item label="帖子标题" prop="title" class="form-item">
            <el-input
              v-model="form.title"
              placeholder="请输入有意义的标题，吸引更多回复"
              maxlength="100"
              show-word-limit
              class="title-input"
            >
              <template #prefix>
                <span class="input-icon">✎</span>
              </template>
            </el-input>
          </el-form-item>

          <!-- 分类选择 -->
          <el-form-item label="选择分类" class="form-item">
            <div class="category-tags">
              <el-tag
                v-for="cat in categories"
                :key="cat.value"
                :class="{ active: form.category === cat.value }"
                class="category-tag"
                @click="selectCategory(cat.value)"
              >
                <span class="tag-icon">{{ cat.icon }}</span>
                {{ cat.label }}
              </el-tag>
            </div>
          </el-form-item>

          <!-- 关联剧目（可选） -->
          <el-form-item label="关联剧目（可选）" class="form-item">
            <el-select
              v-model="form.relatedOperaId"
              placeholder="选择相关剧目"
              clearable
              filterable
              class="opera-select"
            >
              <el-option
                v-for="op in operaOptions"
                :key="op.id"
                :label="`${op.name}（${op.category}）`"
                :value="op.id"
              />
            </el-select>
          </el-form-item>

          <!-- 内容输入 -->
          <el-form-item label="帖子内容" prop="content" class="form-item">
            <el-input
              v-model="form.content"
              type="textarea"
              :rows="10"
              placeholder="请详细描述您想分享的内容..."
              maxlength="5000"
              show-word-limit
              class="content-input"
            />
          </el-form-item>

          <!-- 提交按钮 -->
          <el-form-item class="form-actions">
            <div class="button-group">
              <el-button 
                type="primary" 
                class="submit-btn"
                @click="submitPost" 
                :loading="submitting"
              >
                <span v-if="!submitting" class="btn-content">
                  <span class="btn-icon">✓</span>
                  {{ isEditMode ? '保存修改' : '发布帖子' }}
                </span>
                <span v-else>{{ isEditMode ? '保存中...' : '发布中...' }}</span>
              </el-button>
              <el-button class="cancel-btn" @click="goBack">
                返回
              </el-button>
            </div>
          </el-form-item>
        </el-form>
      </el-card>
    </div>

    <!-- 底部装饰 -->
    <div class="footer-decoration">
      <span class="footer-text">戏曲文化交流平台</span>
    </div>
  </div>
</template>

<script>
export default {
  name: 'CreatePostView',
  data() {
    return {
      form: {
        title: '',
        category: '戏曲评论',
        content: '',
        relatedOperaId: null
      },
      operaOptions: [],
      rules: {
        title: [
          { required: true, message: '请输入标题', trigger: 'blur' },
          { min: 2, max: 100, message: '标题长度在 2 到 100 个字符', trigger: 'blur' }
        ],
        content: [
          { required: true, message: '请输入内容', trigger: 'blur' },
          { min: 5, message: '内容至少 5 个字符', trigger: 'blur' }
        ]
      },
      categories: [
        { label: '戏曲评论', value: '戏曲评论', icon: '📝' },
        { label: '学习交流', value: '学习交流', icon: '💬' },
        { label: '剧目推荐', value: '剧目推荐', icon: '⭐' },
        { label: '活动招募', value: '活动招募', icon: '🎭' },
        { label: '其他', value: '其他', icon: '📌' }
      ],
      submitting: false,
      isEditMode: false,
      editPostId: null,
      loadingPost: false
    }
  },
  mounted() {
    this.isEditMode = this.$route.name === 'edit-post'
    if (this.isEditMode) {
      this.editPostId = this.$route.params.id
      this.loadPostForEdit()
    }
    this.loadOperaOptions()
  },
  methods: {
    async loadOperaOptions() {
      try {
        const res = await this.$axios.get('/opera/list', { params: { page: 1, size: 100 } })
        if (res.data.success) {
          this.operaOptions = res.data.list || res.data.operas || []
        }
      } catch (e) {
        console.error(e)
      }
    },
    selectCategory(value) {
      this.form.category = value
    },
    async loadPostForEdit() {
      this.loadingPost = true
      try {
        const response = await this.$axios.get(`/post/${this.editPostId}`)
        if (response.data.success && response.data.post) {
          const post = response.data.post
          this.form.title = post.title
          this.form.content = post.content
          this.form.category = post.category || '戏曲评论'
        } else {
          this.$message.error('帖子不存在')
          this.$router.push({ path: '/profile', query: { tab: 'posts' } })
        }
      } catch (error) {
        this.$message.error('加载帖子失败')
        this.$router.push({ path: '/profile', query: { tab: 'posts' } })
      } finally {
        this.loadingPost = false
      }
    },
    async submitPost() {
      if (!this.form.title || this.form.title.trim().length < 2) {
        this.$message.warning('标题至少需要 2 个字符')
        return
      }
      if (!this.form.content || this.form.content.trim().length < 5) {
        this.$message.warning('内容至少需要 5 个字符')
        return
      }
      if (!this.form.category) {
        this.form.category = '戏曲评论'
      }

      this.submitting = true
      try {
        let response
        if (this.isEditMode) {
          response = await this.$axios.put(`/post/${this.editPostId}`, {
            title: this.form.title.trim(),
            category: this.form.category,
            content: this.form.content.trim()
          })
        } else {
          let content = this.form.content.trim()
          if (this.form.relatedOperaId) {
            const op = this.operaOptions.find(o => o.id === this.form.relatedOperaId)
            if (op) content += `\n\n【关联剧目：${op.name}】`
          }
          response = await this.$axios.post('/post/create', {
            title: this.form.title.trim(),
            category: this.form.category,
            content
          })
        }

        if (response.data.success) {
          this.$message.success(this.isEditMode ? '修改成功！' : '发布成功！')
          this.$router.push({ path: '/profile', query: { tab: 'posts' } })
        } else {
          this.$message.error(response.data.message || (this.isEditMode ? '修改失败' : '发布失败'))
        }
      } catch (error) {
        console.error(this.isEditMode ? '修改帖子失败:' : '发布帖子失败:', error)
        const msg = error.response?.data?.message
        if (error.response?.status === 401) {
          this.$message.error('登录已过期，请重新登录')
          this.$router.push('/login')
        } else {
          this.$message.error(msg || '发布失败，请检查网络或稍后重试')
        }
      } finally {
        this.submitting = false
      }
    },
    goBack() {
      this.$router.back()
    }
  }
}
</script>

<style scoped>
/* CSS 变量 - 中国风配色 */
/* 颜色变量定义在页面根元素上（scoped 样式中的 :root 不会生效） */
.create-post-page {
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
.create-post-page {
  min-height: 100vh;
  background: linear-gradient(180deg, var(--chinese-white) 0%, #FAFAFA 100%);
  padding-bottom: 60px;
}

/* 面包屑导航 */
.breadcrumb-wrapper {
  padding: 20px 40px;
  max-width: 900px;
  margin: 0 auto;
}

.breadcrumb :deep(.el-breadcrumb__item) {
  font-family: 'STKaiti', serif;
}

.breadcrumb :deep(.el-breadcrumb__inner) {
  color: var(--chinese-red);
}

.breadcrumb :deep(.el-breadcrumb__separator) {
  color: var(--chinese-gold);
}

/* 主内容区域 */
.content-wrapper {
  max-width: 800px;
  margin: 0 auto;
  padding: 0 20px;
}

/* 表单卡片 */
.form-card {
  border-radius: 16px;
  border: none;
  box-shadow: 0 10px 40px rgba(0, 0, 0, 0.08);
  background: linear-gradient(180deg, #FFFFFF 0%, var(--chinese-white) 100%);
}

/* 卡片标题 */
.card-header {
  text-align: center;
  margin-bottom: 32px;
  padding-bottom: 24px;
  border-bottom: 2px solid rgba(212, 175, 55, 0.2);
}

.header-decoration {
  display: flex;
  align-items: center;
  justify-content: center;
  gap: 16px;
  margin-bottom: 16px;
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
  font-size: 28px;
}

.card-title {
  font-family: 'STKaiti', 'KaiTi', serif;
  font-size: 28px;
  color: var(--chinese-red);
  margin: 0 0 8px 0;
  letter-spacing: 4px;
}

.card-subtitle {
  font-size: 14px;
  color: #888;
  margin: 0;
}

/* 表单样式 */
.post-form {
  padding: 0 10px;
}

.form-item {
  margin-bottom: 24px;
}

.form-item :deep(.el-form-item__label) {
  font-family: 'STKaiti', serif;
  font-size: 16px;
  color: var(--chinese-black);
  padding-bottom: 8px;
}

.title-input :deep(.el-input__inner) {
  border-radius: 12px;
  padding: 12px 16px 12px 40px;
  border: 2px solid #E8E8E8;
  font-size: 15px;
  transition: all 0.3s ease;
}

.title-input :deep(.el-input__inner:focus) {
  border-color: var(--chinese-red);
  box-shadow: 0 0 0 3px rgba(198, 45, 45, 0.1);
}

.input-icon {
  font-size: 18px;
  color: var(--chinese-gold);
  margin-left: 4px;
}

/* 分类标签 */
.category-tags {
  display: flex;
  flex-wrap: wrap;
  gap: 12px;
}

.category-tag {
  padding: 10px 20px;
  border-radius: 20px;
  cursor: pointer;
  transition: all 0.3s ease;
  border: 2px solid #E8E8E8;
  background: #FAFAFA;
  font-size: 14px;
}

.category-tag:hover {
  border-color: var(--chinese-red);
  background: rgba(198, 45, 45, 0.05);
}

.category-tag.active {
  border-color: var(--chinese-red);
  background: linear-gradient(135deg, var(--chinese-red) 0%, var(--chinese-red-dark) 100%);
  color: white;
}

.tag-icon {
  margin-right: 6px;
}

/* 内容输入 */
.content-input :deep(.el-textarea__inner) {
  border-radius: 12px;
  padding: 16px;
  border: 2px solid #E8E8E8;
  font-size: 15px;
  line-height: 1.8;
  transition: all 0.3s ease;
  resize: none;
}

.content-input :deep(.el-textarea__inner:focus) {
  border-color: var(--chinese-red);
  box-shadow: 0 0 0 3px rgba(198, 45, 45, 0.1);
}

/* 提交按钮 */
.form-actions {
  margin-top: 32px;
}

.button-group {
  display: flex;
  gap: 16px;
}

.submit-btn {
  flex: 1;
  height: 52px;
  background: linear-gradient(135deg, var(--chinese-red) 0%, var(--chinese-red-dark) 100%);
  border: none;
  border-radius: 12px;
  font-size: 17px;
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
  font-size: 18px;
}

.cancel-btn {
  height: 52px;
  padding: 0 40px;
  background: transparent;
  border: 2px solid #E8E8E8;
  border-radius: 12px;
  font-size: 16px;
  color: #666;
  transition: all 0.3s ease;
}

.cancel-btn:hover {
  border-color: var(--chinese-gold);
  color: var(--chinese-gold);
  background: rgba(212, 175, 55, 0.05);
}

/* 底部装饰 */
.footer-decoration {
  text-align: center;
  margin-top: 60px;
}

.footer-text {
  font-family: 'STKaiti', serif;
  font-size: 14px;
  color: #AAA;
  letter-spacing: 4px;
}

/* 响应式适配 */
@media (max-width: 768px) {
  .breadcrumb-wrapper {
    padding: 16px;
  }

  .content-wrapper {
    padding: 0 16px;
  }

  .card-title {
    font-size: 24px;
    letter-spacing: 2px;
  }

  .category-tags {
    gap: 8px 12px;
  }

  .category-tag {
    padding: 8px 16px;
    font-size: 13px;
  }

  .button-group {
    flex-direction: column;
  }

  .submit-btn,
  .cancel-btn {
    width: 100%;
  }
}
</style>
