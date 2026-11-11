<template>
  <div class="post-detail-page" v-loading="loading">
    <div class="main-content" v-if="post">
      <!-- 返回按钮 -->
      <div class="back-button">
        <el-button @click="goBack" size="large">
          <el-icon><ArrowLeft /></el-icon> 返回
        </el-button>
      </div>

      <!-- 帖子主体 -->
      <el-card class="post-card">
        <div class="post-header">
          <h1 class="post-title">{{ post.title }}</h1>
          <div class="post-meta">
            <div class="author-info">
              <el-avatar :size="48" class="author-avatar">
                {{ post.username?.charAt(0) || '游' }}
              </el-avatar>
              <div class="author-details">
                <span class="author-name">{{ post.username || '匿名用户' }}</span>
                <span class="post-time">{{ formatTime(post.createdAt) }}</span>
              </div>
            </div>
            <div class="post-stats">
              <span class="stat-item">
                <el-icon><View /></el-icon>
                {{ post.viewCount || 0 }}
              </span>
            </div>
          </div>
        </div>

        <div class="post-body">
          <p class="post-content">{{ post.content }}</p>
        </div>

        <div class="post-actions">
          <el-button 
            :type="isLiked ? 'danger' : 'default'" 
            class="like-btn"
            @click="handleLike"
          >
            <span class="like-icon">{{ isLiked ? '❤' : '♡' }}</span>
            {{ likeCount }}
          </el-button>
          <template v-if="isPostOwner">
            <el-button @click="goToEditPost">编辑帖子</el-button>
            <el-button type="danger" @click="deletePost">删除帖子</el-button>
          </template>
        </div>
      </el-card>

      <!-- 评论区 -->
      <div class="comments-section">
        <h3 class="comments-title">
          <span class="title-decoration"></span>
          评论区
          <span class="comment-count">({{ comments.length }})</span>
          <span class="title-decoration"></span>
        </h3>

        <!-- 评论列表 -->
        <div class="comments-list">
          <div 
            v-for="comment in comments" 
            :key="comment.id" 
            class="comment-item"
          >
            <el-avatar :size="40" class="comment-avatar">
              {{ comment.username?.charAt(0) || '游' }}
            </el-avatar>
            <div class="comment-content">
              <div class="comment-header">
                <span class="comment-author">{{ comment.username || '匿名用户' }}</span>
                <span class="comment-time">{{ formatTime(comment.createdAt) }}</span>
              </div>
              <p v-if="editingCommentId !== comment.id" class="comment-text">{{ comment.content }}</p>
              <el-input
                v-else
                v-model="editingCommentContent"
                type="textarea"
                :rows="3"
                class="edit-comment-input"
              />
              <div v-if="canManageComment(comment)" class="comment-actions">
                <template v-if="editingCommentId !== comment.id">
                  <el-button v-if="isCommentOwner(comment)" size="small" link type="primary" @click="startEditComment(comment)">编辑</el-button>
                  <el-button size="small" link type="danger" @click="deleteComment(comment.id)">删除</el-button>
                </template>
                <template v-else>
                  <el-button size="small" link type="primary" @click="saveEditComment(comment.id)">保存</el-button>
                  <el-button size="small" link @click="cancelEditComment">取消</el-button>
                </template>
              </div>
            </div>
          </div>

          <div v-if="comments.length === 0" class="no-comments">
            暂无评论，快来抢沙发吧！
          </div>
        </div>

        <!-- 发表评论 -->
        <div class="comment-form">
          <h4 class="form-title">发表评论</h4>
          <el-input
            v-model="newComment"
            type="textarea"
            :rows="4"
            placeholder="请输入评论内容，回车发送..."
            class="comment-input"
            @keyup.enter.ctrl="submitComment"
          />
          <el-button 
            type="primary" 
            class="submit-btn"
            @click="submitComment"
            :loading="submitting"
          >
            发表评论
          </el-button>
        </div>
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
import { ArrowLeft, View } from '@element-plus/icons-vue'

export default {
  name: 'PostDetailView',
  components: {
    ArrowLeft,
    View
  },
  data() {
    return {
      post: null,
      comments: [],
      loading: false,
      newComment: '',
      submitting: false,
      isLiked: false,
      likeCount: 0,
      isPostOwner: false,
      editingCommentId: null,
      editingCommentContent: ''
    }
  },
  computed: {
    currentUserId() {
      try {
        return JSON.parse(localStorage.getItem('userInfo') || '{}').id
      } catch {
        return null
      }
    }
  },
  mounted() {
    this.loadPostDetail()
    this.loadLikeStatus()
  },
  methods: {
    async loadPostDetail() {
      const postId = this.$route.params.id
      this.loading = true

      try {
        const response = await this.$axios.get(`/post/${postId}`)
        
        if (response.data.success) {
          this.post = response.data.post
          this.comments = response.data.comments || []
          this.likeCount = this.post.likeCount || 0
          this.isPostOwner = response.data.isPostOwner === true
        } else {
          this.$message.error(response.data.message || '帖子不存在')
        }
      } catch (error) {
        console.error('加载帖子详情失败:', error)
        this.$message.error('加载帖子详情失败')
      } finally {
        this.loading = false
      }
    },
    handleLike() {
      const token = localStorage.getItem('token')
      if (!token) {
        this.$message.warning('请先登录')
        this.$router.push('/login')
        return
      }
      this.$axios.post(`/post/${this.post.id}/like`).then((res) => {
        if (res.data.success) {
          this.isLiked = res.data.liked === true
          this.likeCount = res.data.likeCount
          this.$message.success(this.isLiked ? '点赞成功' : '已取消点赞')
        }
      }).catch(() => {
        this.$message.error('操作失败')
      })
    },
    async loadLikeStatus() {
      const token = localStorage.getItem('token')
      if (!token) return
      try {
        const res = await this.$axios.get('/like/status', {
          params: { targetType: 'post', targetId: Number(this.$route.params.id) }
        })
        if (res.data?.success) {
          this.isLiked = !!res.data.data?.liked
        }
      } catch (_) {
        // 忽略
      }
    },
    async submitComment() {
      const token = localStorage.getItem('token')
      if (!token) {
        this.$message.warning('请先登录')
        this.$router.push('/login')
        return
      }

      if (!this.newComment.trim()) {
        this.$message.warning('请输入评论内容')
        return
      }

      this.submitting = true

      try {
        const response = await this.$axios.post('/post/comment', {
          postId: this.post.id,
          content: this.newComment.trim()
        })

        if (response.data.success) {
          this.$message.success('评论成功')
          this.newComment = ''
          await this.reloadComments()
        }
      } catch (error) {
        console.error('评论失败:', error)
        this.$message.error('评论失败，请稍后重试')
      } finally {
        this.submitting = false
      }
    },
    async reloadComments() {
      const res = await this.$axios.get(`/post/comments/${this.post.id}`)
      if (res.data.success) {
        this.comments = res.data.comments || []
      }
    },
    isCommentOwner(comment) {
      return this.currentUserId && comment.userId == this.currentUserId
    },
    canManageComment(comment) {
      return this.isPostOwner || this.isCommentOwner(comment)
    },
    startEditComment(comment) {
      this.editingCommentId = comment.id
      this.editingCommentContent = comment.content
    },
    cancelEditComment() {
      this.editingCommentId = null
      this.editingCommentContent = ''
    },
    async saveEditComment(commentId) {
      if (!this.editingCommentContent.trim()) {
        this.$message.warning('评论内容不能为空')
        return
      }
      try {
        const res = await this.$axios.put(`/post/comment/${commentId}`, { content: this.editingCommentContent.trim() })
        if (res.data.success) {
          this.$message.success('修改成功')
          this.cancelEditComment()
          await this.reloadComments()
        }
      } catch (e) {
        this.$message.error(e.response?.data?.message || '修改失败')
      }
    },
    async deleteComment(commentId) {
      try {
        await this.$confirm('确定删除这条评论吗？', '提示', { type: 'warning' })
        const res = await this.$axios.delete(`/post/comment/${commentId}`)
        if (res.data.success) {
          this.$message.success('删除成功')
          this.comments = this.comments.filter(c => c.id !== commentId)
        }
      } catch (e) {
        if (e !== 'cancel') {
          this.$message.error(e.response?.data?.message || '删除失败')
        }
      }
    },
    goToEditPost() {
      this.$router.push(`/profile/posts/edit/${this.post.id}`)
    },
    async deletePost() {
      try {
        await this.$confirm('确定删除这篇帖子吗？', '提示', { type: 'warning' })
        const res = await this.$axios.delete(`/post/${this.post.id}`)
        if (res.data.success) {
          this.$message.success('删除成功')
          this.$router.push({ path: '/profile', query: { tab: 'posts' } })
        }
      } catch (e) {
        if (e !== 'cancel') {
          this.$message.error(e.response?.data?.message || '删除失败')
        }
      }
    },
    goBack() {
      this.$router.push('/community')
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
.post-detail-page {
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

/* 主内容 */
.main-content {
  max-width: 900px;
  margin: 0 auto;
  padding: 32px 24px;
}

.back-button {
  margin-bottom: 24px;
}

/* 帖子卡片 */
.post-card {
  border: none;
  border-radius: 16px;
  overflow: hidden;
  background: white;
  box-shadow: 0 8px 32px rgba(0, 0, 0, 0.08);
  margin-bottom: 32px;
}

.post-header {
  padding: 32px;
  border-bottom: 1px solid #f0f0f0;
}

.post-title {
  font-size: 28px;
  color: var(--chinese-black);
  font-family: 'STKaiti', 'KaiTi', serif;
  margin: 0 0 20px 0;
  letter-spacing: 2px;
  line-height: 1.4;
}

.post-meta {
  display: flex;
  justify-content: space-between;
  align-items: center;
}

.author-info {
  display: flex;
  align-items: center;
  gap: 14px;
}

.author-avatar {
  background: linear-gradient(135deg, var(--porcelain-blue), var(--jade-green));
  color: white;
  font-size: 18px;
}

.author-details {
  display: flex;
  flex-direction: column;
  gap: 4px;
}

.author-name {
  font-size: 16px;
  font-weight: 500;
  color: var(--chinese-black);
}

.post-time {
  font-size: 13px;
  color: #888;
}

.post-stats {
  display: flex;
  gap: 16px;
}

.stat-item {
  display: flex;
  align-items: center;
  gap: 4px;
  font-size: 14px;
  color: #888;
}

.post-body {
  padding: 32px;
}

.post-content {
  font-size: 16px;
  line-height: 2;
  color: #333;
  white-space: pre-wrap;
  margin: 0;
}

.post-actions {
  padding: 20px 32px;
  border-top: 1px solid #f0f0f0;
  display: flex;
  gap: 16px;
  align-items: center;
  flex-wrap: wrap;
}

.like-btn {
  padding: 10px 24px;
  border-radius: 20px;
  border: 2px solid #eee;
  transition: all 0.3s ease;
}

.like-btn:hover {
  border-color: var(--chinese-red);
}

.like-icon {
  margin-right: 6px;
}

/* 评论区 */
.comments-section {
  background: white;
  border-radius: 16px;
  padding: 32px;
  box-shadow: 0 8px 32px rgba(0, 0, 0, 0.08);
}

.comments-title {
  display: flex;
  align-items: center;
  justify-content: center;
  gap: 16px;
  font-size: 22px;
  color: var(--chinese-red);
  font-family: 'STKaiti', 'KaiTi', serif;
  margin: 0 0 28px 0;
}

.title-decoration {
  width: 40px;
  height: 2px;
  background: linear-gradient(90deg, var(--chinese-gold), transparent);
}

.title-decoration:last-child {
  background: linear-gradient(90deg, transparent, var(--chinese-gold));
}

.comment-count {
  font-size: 16px;
  color: #888;
}

.comments-list {
  margin-bottom: 32px;
}

.comment-item {
  display: flex;
  gap: 14px;
  padding: 20px 0;
  border-bottom: 1px solid #f5f5f5;
}

.comment-item:last-child {
  border-bottom: none;
}

.comment-avatar {
  background: linear-gradient(135deg, var(--porcelain-blue), var(--jade-green));
  color: white;
  flex-shrink: 0;
}

.comment-content {
  flex: 1;
}

.comment-header {
  display: flex;
  gap: 12px;
  align-items: center;
  margin-bottom: 8px;
}

.comment-author {
  font-size: 15px;
  font-weight: 500;
  color: var(--chinese-black);
}

.comment-time {
  font-size: 12px;
  color: #aaa;
}

.comment-text {
  font-size: 15px;
  line-height: 1.6;
  color: #444;
  margin: 8px 0 0;
}

.comment-actions {
  margin-top: 8px;
  display: flex;
  gap: 8px;
}

.edit-comment-input {
  margin-top: 8px;
}

.no-comments {
  text-align: center;
  padding: 40px;
  color: #888;
  font-size: 15px;
}

/* 评论表单 */
.comment-form {
  border-top: 1px solid #f0f0f0;
  padding-top: 24px;
}

.form-title {
  font-size: 16px;
  color: var(--chinese-black);
  margin: 0 0 16px 0;
}

.comment-input :deep(.el-textarea__inner) {
  border-radius: 12px;
  padding: 16px;
  border-color: #eee;
}

.comment-input :deep(.el-textarea__inner:focus) {
  border-color: var(--chinese-red);
}

.submit-btn {
  margin-top: 16px;
  background: linear-gradient(135deg, var(--chinese-red), var(--blood-red));
  border: none;
  padding: 12px 36px;
  border-radius: 20px;
}

.submit-btn:hover {
  background: linear-gradient(135deg, var(--blood-red), #6B0000);
}

/* 底部 */
.footer {
  background: linear-gradient(135deg, var(--chinese-black) 0%, #2a2a2a 100%);
  padding: 40px 20px;
  text-align: center;
  margin-top: 40px;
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
  .post-title {
    font-size: 22px;
  }
  
  .post-meta {
    flex-direction: column;
    gap: 16px;
    align-items: flex-start;
  }
  
  .comments-section {
    padding: 20px;
  }
}
</style>
