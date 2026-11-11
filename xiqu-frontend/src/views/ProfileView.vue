<template>
  <div class="profile-page">
    <div class="page-header">
      <h2 class="page-title">个人中心</h2>
      <p class="page-subtitle">管理账号与内容</p>
    </div>

    <div class="main-content">
      <!-- 用户信息卡片 -->
      <div class="user-card xiqu-card" v-loading="profileLoading">
        <div class="avatar-section">
          <el-avatar :size="88" :src="profile.avatar" class="profile-avatar" @click="triggerAvatarUpload">
            {{ profile.username?.charAt(0) || '用' }}
          </el-avatar>
          <input ref="avatarInput" type="file" accept="image/*" hidden @change="handleAvatarChange" />
          <p class="avatar-tip">点击头像上传</p>
        </div>
        <div class="user-meta">
          <h3>{{ profile.nickname || profile.username }}</h3>
          <p class="user-email">{{ profile.email }}</p>
          <div class="interest-tags">
            <el-tag v-for="tag in interests" :key="tag" size="small" type="danger" effect="plain">{{ tag }}</el-tag>
            <el-button size="small" link type="primary" @click="$router.push('/interests')">修改兴趣</el-button>
          </div>
          <el-input v-model="bioForm.bio" type="textarea" :rows="2" placeholder="个人简介..." class="bio-input" />
          <div class="bio-actions">
            <el-button type="primary" size="small" :loading="bioLoading" @click="saveBio">保存简介</el-button>
          </div>
        </div>
        <el-button class="logout-btn" size="small" round @click="handleLogout">退出登录</el-button>
      </div>

      <el-tabs v-model="activeTab" class="profile-tabs" @tab-change="handleTabChange">
        <!-- 账号设置 -->
        <el-tab-pane label="账号设置" name="account">
          <el-card class="section-card" v-loading="profileLoading">
            <h3 class="section-title">基本信息</h3>
            <el-form label-width="100px" class="account-form">
              <el-form-item label="当前用户名">
                <span class="current-value">{{ profile.username }}</span>
              </el-form-item>
              <el-form-item label="修改用户名">
                <div class="input-action-row">
                  <el-input v-model="usernameForm.username" placeholder="新用户名（2-20字符）" maxlength="20" />
                  <el-button type="primary" class="action-btn" @click="updateUsername" :loading="usernameLoading">保存</el-button>
                </div>
              </el-form-item>
              <el-form-item label="当前邮箱">
                <span class="current-value">{{ profile.email || '未设置' }}</span>
              </el-form-item>
              <el-form-item label="修改邮箱">
                <div class="input-action-row">
                  <el-input v-model="emailForm.email" placeholder="新邮箱地址" />
                  <el-button type="primary" class="action-btn" @click="updateEmail" :loading="emailLoading">保存</el-button>
                </div>
              </el-form-item>
            </el-form>

            <h3 class="section-title">修改密码</h3>
            <el-form label-width="100px" class="account-form">
              <el-form-item label="原密码">
                <el-input v-model="passwordForm.oldPassword" type="password" autocomplete="off" show-password placeholder="请输入原密码" />
              </el-form-item>
              <el-form-item label="新密码">
                <el-input v-model="passwordForm.newPassword" type="password" autocomplete="off" show-password placeholder="8-32位，含字母和数字" />
              </el-form-item>
              <el-form-item label="确认密码">
                <div class="input-action-row">
                  <el-input v-model="passwordForm.confirmPassword" type="password" autocomplete="off" show-password placeholder="再次输入新密码" />
                  <el-button type="primary" class="action-btn" @click="updatePassword" :loading="passwordLoading">修改密码</el-button>
                </div>
              </el-form-item>
            </el-form>

            <div class="account-footer">
              <el-button class="delete-account-btn" text type="danger" size="small" @click="showDeleteDialog = true">注销账号</el-button>
            </div>
          </el-card>
        </el-tab-pane>

        <!-- 我的帖子 -->
        <el-tab-pane label="我的帖子" name="posts">
          <div class="posts-toolbar">
            <el-button type="primary" @click="goToCreatePost">
              <span class="btn-icon">+</span> 发布新帖
            </el-button>
          </div>
          <div class="post-list" v-loading="postsLoading">
            <el-card v-for="post in myPosts" :key="post.id" class="post-item">
              <div class="post-item-header">
                <h4 class="post-item-title" @click="goToPostDetail(post.id)">{{ post.title }}</h4>
                <div class="post-item-actions">
                  <el-button size="small" text type="primary" @click="goToEditPost(post.id)">编辑</el-button>
                  <el-button size="small" text @click="openCommentsDialog(post)">评论</el-button>
                  <el-button size="small" text type="danger" @click="deletePost(post.id)">删除</el-button>
                </div>
              </div>
              <p class="post-item-preview">{{ post.content }}</p>
              <div class="post-item-meta">
                <span>{{ post.category || '未分类' }}</span>
                <span>浏览 {{ post.viewCount || 0 }}</span>
                <span>评论 {{ post.commentCount || 0 }}</span>
                <span>{{ formatTime(post.createdAt) }}</span>
              </div>
            </el-card>
            <div v-if="!postsLoading && myPosts.length === 0" class="empty-state">
              <p>还没有发布帖子</p>
              <el-button type="primary" @click="goToCreatePost">去发布</el-button>
            </div>
          </div>
          <div class="pagination-wrapper" v-if="postsTotal > postsPageSize">
            <el-pagination
              v-model:current-page="postsPage"
              :page-size="postsPageSize"
              :total="postsTotal"
              layout="prev, pager, next"
              background
              @current-change="loadMyPosts"
            />
          </div>
        </el-tab-pane>

        <!-- 我的评论 -->
        <el-tab-pane label="我的评论" name="comments">
          <div class="comment-list" v-loading="commentsLoading">
            <el-card v-for="item in myComments" :key="item.id" class="comment-item">
              <div class="comment-item-header">
                <span class="comment-post-title" @click="goToPostDetail(item.postId)">
                  《{{ item.postTitle }}》
                </span>
                <span class="comment-time">{{ formatTime(item.createdAt) }}</span>
              </div>
              <p class="comment-content" v-if="editingCommentId !== item.id">{{ item.content }}</p>
              <el-input
                v-else
                v-model="editingCommentContent"
                type="textarea"
                :rows="3"
                class="edit-comment-input"
              />
              <div class="comment-item-actions">
                <template v-if="editingCommentId !== item.id">
                  <el-button size="small" text type="primary" @click="startEditComment(item)">编辑</el-button>
                  <el-button size="small" text @click="goToPostDetail(item.postId)">查看帖子</el-button>
                  <el-button size="small" text type="danger" @click="deleteMyComment(item.id)">删除</el-button>
                </template>
                <template v-else>
                  <el-button size="small" type="primary" @click="saveEditComment(item.id)">保存</el-button>
                  <el-button size="small" text @click="cancelEditComment">取消</el-button>
                </template>
              </div>
              <p v-if="item.isMyPost" class="comment-tip">此评论在您自己的帖子上，也可在「我的帖子」中管理</p>
            </el-card>
            <div v-if="!commentsLoading && myComments.length === 0" class="empty-state">
              <p>还没有发表评论</p>
              <el-button @click="goToCommunity">去社区看看</el-button>
            </div>
          </div>
          <div class="pagination-wrapper" v-if="commentsTotal > commentsPageSize">
            <el-pagination
              v-model:current-page="commentsPage"
              :page-size="commentsPageSize"
              :total="commentsTotal"
              layout="prev, pager, next"
              background
              @current-change="loadMyComments"
            />
          </div>
        </el-tab-pane>

        <!-- 我的收藏 -->
        <el-tab-pane label="我的收藏" name="favorites">
          <div class="favorite-list" v-loading="favoritesLoading">
            <el-card
              v-for="item in favorites"
              :key="item.id"
              class="favorite-item"
              @click="goToOpera(item.id)"
            >
              <div class="favorite-cover">
                <img v-if="item.imageUrl" :src="item.imageUrl" :alt="item.name" />
                <span v-else class="favorite-cover-placeholder">戏</span>
              </div>
              <div class="favorite-info">
                <h4>{{ item.name }}</h4>
                <div class="favorite-meta">
                  <el-tag size="small" type="danger" effect="plain">{{ item.category }}</el-tag>
                  <span v-if="item.era">{{ item.era }}</span>
                  <span v-if="item.duration">{{ item.duration }} 分钟</span>
                  <span>浏览 {{ item.viewCount || 0 }}</span>
                </div>
                <p class="favorite-synopsis">{{ item.synopsis }}</p>
              </div>
              <el-button size="small" type="danger" text @click.stop="removeFavorite(item.id)">
                取消收藏
              </el-button>
            </el-card>
            <div v-if="!favoritesLoading && favorites.length === 0" class="empty-state">
              <p>还没有收藏任何剧目</p>
              <el-button @click="$router.push('/operas')">去剧目库看看</el-button>
            </div>
          </div>
        </el-tab-pane>
      </el-tabs>
    </div>

    <!-- 帖子评论管理对话框 -->
    <el-dialog v-model="commentsDialogVisible" :title="'管理评论 - ' + (currentPost?.title || '')" width="600px">
      <div v-loading="dialogCommentsLoading">
        <div v-for="c in postComments" :key="c.id" class="dialog-comment">
          <div class="dialog-comment-header">
            <span class="dialog-comment-author">{{ c.username || '用户' }}</span>
            <span class="dialog-comment-time">{{ formatTime(c.createdAt) }}</span>
          </div>
          <p class="dialog-comment-text">{{ c.content }}</p>
          <el-button
            v-if="c.userId !== currentUserId"
            size="small"
            type="danger"
            @click="deletePostComment(c.id)"
          >删除评论</el-button>
          <span v-else class="own-comment-tag">我的评论</span>
        </div>
        <div v-if="postComments.length === 0" class="empty-state">暂无评论</div>
      </div>
    </el-dialog>

    <!-- 注销账号对话框 -->
    <el-dialog v-model="showDeleteDialog" title="注销账号" width="420px">
      <p class="delete-warning">注销后账号将无法恢复，您的帖子和评论将被隐藏。请输入密码确认：</p>
      <el-input v-model="deletePassword" type="password" autocomplete="off" show-password placeholder="请输入密码" />
      <template #footer>
        <el-button @click="showDeleteDialog = false">取消</el-button>
        <el-button type="danger" @click="deleteAccount" :loading="deleteLoading">确认注销</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script>
import { clearAuthData, saveAuthData } from '@/api/http'

export default {
  name: 'ProfileView',
  data() {
    return {
      activeTab: 'account',
      profile: {},
      interests: [],
      bioForm: { bio: '' },
      bioLoading: false,
      avatarLoading: false,
      profileLoading: false,
      usernameForm: { username: '' },
      emailForm: { email: '' },
      passwordForm: { oldPassword: '', newPassword: '', confirmPassword: '' },
      usernameLoading: false,
      emailLoading: false,
      passwordLoading: false,
      myPosts: [],
      postsLoading: false,
      postsPage: 1,
      postsPageSize: 10,
      postsTotal: 0,
      myComments: [],
      commentsLoading: false,
      commentsPage: 1,
      commentsPageSize: 10,
      commentsTotal: 0,
      editingCommentId: null,
      editingCommentContent: '',
      commentsDialogVisible: false,
      currentPost: null,
      postComments: [],
      dialogCommentsLoading: false,
      showDeleteDialog: false,
      deletePassword: '',
      deleteLoading: false,
      favorites: [],
      favoritesLoading: false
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
    const tab = this.$route.query.tab
    if (['posts', 'comments', 'account', 'favorites'].includes(tab)) {
      this.activeTab = tab
    }
    this.loadProfile()
    if (this.activeTab === 'posts') this.loadMyPosts()
    if (this.activeTab === 'comments') this.loadMyComments()
    if (this.activeTab === 'favorites') this.loadFavorites()
  },
  methods: {
    handleTabChange(name) {
      this.$router.replace({ query: { tab: name } })
      if (name === 'posts') this.loadMyPosts()
      if (name === 'comments') this.loadMyComments()
      if (name === 'favorites') this.loadFavorites()
    },
    async loadFavorites() {
      this.favoritesLoading = true
      try {
        const res = await this.$axios.get('/favorite/list')
        if (res.data.success) {
          this.favorites = res.data.data?.list || []
        }
      } catch (e) {
        this.$message.error('加载收藏失败')
      } finally {
        this.favoritesLoading = false
      }
    },
    goToOpera(id) {
      this.$router.push(`/opera/${id}`)
    },
    async removeFavorite(id) {
      try {
        const res = await this.$axios.post('/favorite/toggle', null, { params: { operaId: id } })
        if (res.data.success) {
          this.$message.success('已取消收藏')
          this.loadFavorites()
        }
      } catch (e) {
        this.$message.error('操作失败')
      }
    },
    async loadProfile() {
      this.profileLoading = true
      try {
        const res = await this.$axios.get('/user/profile')
        if (res.data.success) {
          this.profile = res.data.userInfo || {}
          this.interests = res.data.interests || []
          this.bioForm.bio = this.profile.bio || ''
          localStorage.setItem('userInfo', JSON.stringify(this.profile))
        }
      } catch (e) {
        this.$message.error('加载资料失败')
      } finally {
        this.profileLoading = false
      }
    },
    triggerAvatarUpload() {
      this.$refs.avatarInput?.click()
    },
    handleAvatarChange(e) {
      const file = e.target.files?.[0]
      if (!file) return
      // 头像图片不限制大小与尺寸
      const reader = new FileReader()
      reader.onload = async () => {
        this.avatarLoading = true
        try {
          const res = await this.$axios.post('/user/avatar', { avatar: reader.result })
          if (res.data.success) {
            this.profile = res.data.userInfo
            localStorage.setItem('userInfo', JSON.stringify(this.profile))
            this.$message.success('头像更新成功')
          }
        } catch (err) {
          this.$message.error('头像上传失败')
        } finally {
          this.avatarLoading = false
        }
      }
      reader.readAsDataURL(file)
    },
    async saveBio() {
      this.bioLoading = true
      try {
        const res = await this.$axios.put('/user/profile', {
          nickname: this.profile.nickname,
          bio: this.bioForm.bio
        })
        if (res.data.success) {
          this.profile = res.data.userInfo
          localStorage.setItem('userInfo', JSON.stringify(this.profile))
          this.$message.success('简介已保存')
        }
      } catch (e) {
        this.$message.error(e.response?.data?.message || '保存失败')
      } finally {
        this.bioLoading = false
      }
    },
    handleLogout() {
      clearAuthData()
      this.$message.success('已退出登录')
      // 整页跳转：确保所有组件的登录态缓存被重置
      window.location.href = '/login'
    },
    async updateUsername() {
      if (!this.usernameForm.username || this.usernameForm.username.trim().length < 2) {
        this.$message.warning('用户名至少2个字符')
        return
      }
      this.usernameLoading = true
      try {
        const res = await this.$axios.put('/user/username', { username: this.usernameForm.username.trim() })
        if (res.data.success) {
          saveAuthData(res.data)
          this.profile = res.data.userInfo
          this.usernameForm.username = ''
          this.$message.success('用户名修改成功')
        } else {
          this.$message.error(res.data.message)
        }
      } catch (e) {
        this.$message.error(e.response?.data?.message || '修改失败')
      } finally {
        this.usernameLoading = false
      }
    },
    async updateEmail() {
      if (!this.emailForm.email?.trim()) {
        this.$message.warning('请输入邮箱')
        return
      }
      this.emailLoading = true
      try {
        const res = await this.$axios.put('/user/email', { email: this.emailForm.email.trim() })
        if (res.data.success) {
          this.profile = res.data.userInfo
          const stored = JSON.parse(localStorage.getItem('userInfo') || '{}')
          localStorage.setItem('userInfo', JSON.stringify({ ...stored, email: res.data.userInfo.email }))
          this.emailForm.email = ''
          this.$message.success('邮箱修改成功')
        } else {
          this.$message.error(res.data.message)
        }
      } catch (e) {
        this.$message.error(e.response?.data?.message || '修改失败')
      } finally {
        this.emailLoading = false
      }
    },
    async updatePassword() {
      const { oldPassword, newPassword, confirmPassword } = this.passwordForm
      if (!oldPassword || !newPassword) {
        this.$message.warning('请填写完整')
        return
      }
      if (newPassword.length < 6) {
        this.$message.warning('新密码至少6位')
        return
      }
      if (newPassword !== confirmPassword) {
        this.$message.warning('两次密码不一致')
        return
      }
      this.passwordLoading = true
      try {
        const res = await this.$axios.put('/user/password', { oldPassword, newPassword })
        if (res.data.success) {
          this.passwordForm = { oldPassword: '', newPassword: '', confirmPassword: '' }
          this.$message.success('密码修改成功')
        } else {
          this.$message.error(res.data.message)
        }
      } catch (e) {
        this.$message.error(e.response?.data?.message || '修改失败')
      } finally {
        this.passwordLoading = false
      }
    },
    async deleteAccount() {
      if (!this.deletePassword) {
        this.$message.warning('请输入密码')
        return
      }
      this.deleteLoading = true
      try {
        const res = await this.$axios.delete('/user/account', { data: { password: this.deletePassword } })
        if (res.data.success) {
          clearAuthData()
          this.$message.success('账号已注销')
          window.location.href = '/login'
        } else {
          this.$message.error(res.data.message)
        }
      } catch (e) {
        this.$message.error(e.response?.data?.message || '注销失败')
      } finally {
        this.deleteLoading = false
      }
    },
    async loadMyPosts() {
      this.postsLoading = true
      try {
        const res = await this.$axios.get('/post/my', { params: { page: this.postsPage, size: this.postsPageSize } })
        if (res.data.success) {
          this.myPosts = res.data.list || []
          this.postsTotal = res.data.total || 0
        }
      } catch (e) {
        this.$message.error('加载帖子失败')
      } finally {
        this.postsLoading = false
      }
    },
    async deletePost(id) {
      try {
        await this.$confirm('确定删除这篇帖子吗？', '提示', { type: 'warning' })
        const res = await this.$axios.delete(`/post/${id}`)
        if (res.data.success) {
          this.$message.success('删除成功')
          this.loadMyPosts()
        }
      } catch (e) {
        if (e !== 'cancel') {
          this.$message.error(e.response?.data?.message || '删除失败')
        }
      }
    },
    async openCommentsDialog(post) {
      this.currentPost = post
      this.commentsDialogVisible = true
      this.dialogCommentsLoading = true
      try {
        const res = await this.$axios.get(`/post/comments/${post.id}`)
        if (res.data.success) {
          this.postComments = res.data.comments || []
        }
      } catch (e) {
        this.$message.error('加载评论失败')
      } finally {
        this.dialogCommentsLoading = false
      }
    },
    async deletePostComment(commentId) {
      try {
        await this.$confirm('确定删除这条评论吗？', '提示', { type: 'warning' })
        const res = await this.$axios.delete(`/post/comment/${commentId}`)
        if (res.data.success) {
          this.$message.success('删除成功')
          this.postComments = this.postComments.filter(c => c.id !== commentId)
          this.loadMyPosts()
        }
      } catch (e) {
        if (e !== 'cancel') {
          this.$message.error(e.response?.data?.message || '删除失败')
        }
      }
    },
    async loadMyComments() {
      this.commentsLoading = true
      try {
        const res = await this.$axios.get('/post/my-comments', { params: { page: this.commentsPage, size: this.commentsPageSize } })
        if (res.data.success) {
          this.myComments = res.data.list || []
          this.commentsTotal = res.data.total || 0
        }
      } catch (e) {
        this.$message.error('加载评论失败')
      } finally {
        this.commentsLoading = false
      }
    },
    startEditComment(item) {
      this.editingCommentId = item.id
      this.editingCommentContent = item.content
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
          const item = this.myComments.find(c => c.id === commentId)
          if (item) item.content = this.editingCommentContent.trim()
          this.cancelEditComment()
        }
      } catch (e) {
        this.$message.error(e.response?.data?.message || '修改失败')
      }
    },
    async deleteMyComment(commentId) {
      try {
        await this.$confirm('确定删除这条评论吗？', '提示', { type: 'warning' })
        const res = await this.$axios.delete(`/post/comment/${commentId}`)
        if (res.data.success) {
          this.$message.success('删除成功')
          this.loadMyComments()
        }
      } catch (e) {
        if (e !== 'cancel') {
          this.$message.error(e.response?.data?.message || '删除失败')
        }
      }
    },
    goToCommunity() { this.$router.push('/community') },
    goToCreatePost() { this.$router.push('/profile/posts/create') },
    goToEditPost(id) { this.$router.push(`/profile/posts/edit/${id}`) },
    goToPostDetail(id) { this.$router.push(`/post/${id}`) },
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
      } else if (days < 7) {
        return days + '天前'
      }
      return date.toLocaleDateString('zh-CN')
    }
  }
}
</script>

<style scoped>
.profile-page {
  --chinese-red: #C62D2D;
  --chinese-gold: #D4AF37;
  --chinese-black: #1A1A1A;
  --rice-paper: #F5F5F0;
  min-height: 100vh;
  background: var(--rice-paper);
}

.page-header {
  text-align: center;
  padding: 40px 20px 24px;
  background: linear-gradient(135deg, var(--chinese-black) 0%, #333 100%);
}

.page-title {
  font-size: 36px;
  color: var(--chinese-gold);
  font-family: 'STKaiti', 'KaiTi', serif;
  margin: 0 0 8px;
}

.page-subtitle { color: rgba(255,255,255,0.7); margin: 0; }

.main-content {
  max-width: 900px;
  margin: 0 auto;
  padding: 32px 24px;
}

.user-card {
  display: flex;
  align-items: flex-start;
  gap: 24px;
  padding: 28px;
  margin-bottom: 24px;
  flex-wrap: wrap;
  position: relative;
  background: #fff;
  border-radius: 12px;
  box-shadow: 0 4px 12px rgba(0,0,0,0.06);
  border: 1px solid rgba(198,45,45,0.08);
}

.profile-avatar {
  cursor: pointer;
  border: 3px solid var(--xiqu-gold, #D4AF37);
  background: var(--xiqu-red, #C62D2D);
  color: #fff;
  font-size: 32px;
}

.avatar-tip { font-size: 12px; color: #999; margin-top: 8px; }

.user-meta { flex: 1; min-width: 200px; }
.user-meta h3 { margin: 0 0 4px; color: var(--xiqu-red); font-family: var(--xiqu-font-title, serif); }
.user-email { color: #888; font-size: 14px; margin: 0 0 12px; }
.interest-tags { display: flex; flex-wrap: wrap; gap: 8px; margin-bottom: 12px; align-items: center; }
.bio-input { margin-bottom: 10px; }
.bio-actions { display: flex; justify-content: flex-end; }

/* 退出登录：低调的白底红描边胶囊按钮 */
.logout-btn {
  position: absolute;
  top: 20px;
  right: 20px;
  background: #fff !important;
  color: var(--chinese-red) !important;
  border: 1px solid rgba(198, 45, 45, 0.4) !important;
  font-size: 13px !important;
  transition: all 0.25s;
}
.logout-btn:hover {
  background: var(--chinese-red) !important;
  color: #fff !important;
  border-color: var(--chinese-red) !important;
}

/* 主按钮统一为戏曲红（覆盖 Element 默认蓝） */
.main-content :deep(.el-button--primary:not(.is-link):not(.is-text)) {
  --el-button-bg-color: var(--chinese-red);
  --el-button-border-color: var(--chinese-red);
  --el-button-hover-bg-color: #A82424;
  --el-button-hover-border-color: #A82424;
  --el-button-active-bg-color: #8E1E1E;
  --el-button-active-border-color: #8E1E1E;
  border-radius: 8px;
}

/* 文字型主按钮也用戏曲红 */
.main-content :deep(.el-button--primary.is-text),
.main-content :deep(.el-button--primary.is-link) {
  --el-button-text-color: var(--chinese-red);
  --el-button-hover-text-color: #A82424;
}

/* 我的收藏 */
.favorite-list {
  display: flex;
  flex-direction: column;
  gap: 16px;
}

.favorite-item :deep(.el-card__body) {
  display: flex;
  align-items: center;
  gap: 20px;
  cursor: pointer;
}

.favorite-cover {
  width: 88px;
  height: 116px;
  flex-shrink: 0;
  border-radius: 8px;
  overflow: hidden;
  background: linear-gradient(135deg, var(--chinese-red), #8B0000);
  display: flex;
  align-items: center;
  justify-content: center;
}

.favorite-cover img {
  width: 100%;
  height: 100%;
  object-fit: cover;
}

.favorite-cover-placeholder {
  color: var(--chinese-gold);
  font-size: 32px;
  font-family: 'STKaiti', 'KaiTi', serif;
}

.favorite-info {
  flex: 1;
  min-width: 0;
}

.favorite-info h4 {
  margin: 0 0 8px;
  font-size: 17px;
  color: var(--chinese-red);
  font-family: 'STKaiti', 'KaiTi', serif;
}

.favorite-meta {
  display: flex;
  align-items: center;
  gap: 12px;
  font-size: 12px;
  color: #888;
  margin-bottom: 8px;
}

.favorite-synopsis {
  margin: 0;
  font-size: 13px;
  color: #666;
  line-height: 1.7;
  display: -webkit-box;
  -webkit-line-clamp: 2;
  -webkit-box-orient: vertical;
  overflow: hidden;
}

.profile-tabs :deep(.el-tabs__item.is-active) { color: var(--chinese-red); }
.profile-tabs :deep(.el-tabs__active-bar) { background: var(--chinese-red); }

.section-card { border-radius: 12px; margin-bottom: 24px; }

.section-title {
  font-size: 18px;
  color: var(--chinese-black);
  margin: 0 0 20px;
  padding-bottom: 12px;
  border-bottom: 1px solid #eee;
}

.account-form .el-form-item { margin-bottom: 20px; }

.current-value { color: #666; }

/* 输入框 + 按钮 同行布局，按钮固定不挤压输入框 */
.input-action-row {
  display: flex;
  align-items: center;
  gap: 10px;
  width: 100%;
}
.input-action-row .el-input { flex: 1; }
.action-btn { flex-shrink: 0; min-width: 88px; }

/* 账号卡片底部：低调的注销入口 */
.account-footer {
  margin-top: 28px;
  padding-top: 16px;
  border-top: 1px dashed #eee;
  display: flex;
  justify-content: flex-end;
}
.delete-account-btn {
  color: #bbb !important;
  font-size: 13px !important;
}
.delete-account-btn:hover {
  color: var(--chinese-red) !important;
}

.posts-toolbar { margin-bottom: 20px; display: flex; justify-content: flex-end; }

.btn-icon { font-weight: bold; margin-right: 2px; }

.post-item { margin-bottom: 16px; border-radius: 12px; }

.post-item-header {
  display: flex;
  justify-content: space-between;
  align-items: flex-start;
  gap: 12px;
  margin-bottom: 8px;
}

.post-item-title {
  margin: 0;
  font-size: 18px;
  cursor: pointer;
  color: var(--chinese-black);
}

.post-item-title:hover { color: var(--chinese-red); }

.post-item-actions { display: flex; gap: 8px; flex-shrink: 0; }

.post-item-preview {
  color: #666;
  font-size: 14px;
  margin: 0 0 12px;
  display: -webkit-box;
  -webkit-line-clamp: 2;
  -webkit-box-orient: vertical;
  overflow: hidden;
}

.post-item-meta {
  display: flex;
  gap: 16px;
  font-size: 13px;
  color: #999;
}

.comment-item { margin-bottom: 16px; border-radius: 12px; }

.comment-item-header {
  display: flex;
  justify-content: space-between;
  margin-bottom: 8px;
}

.comment-post-title {
  color: var(--chinese-red);
  cursor: pointer;
  font-weight: 500;
}

.comment-content { margin: 0 0 12px; color: #333; line-height: 1.6; }

.comment-item-actions { display: flex; gap: 8px; }

.comment-tip { font-size: 12px; color: #999; margin: 8px 0 0; }

.edit-comment-input { margin-bottom: 12px; }

.empty-state { text-align: center; padding: 48px 20px; color: #666; }

.pagination-wrapper { display: flex; justify-content: center; padding: 24px; }

.dialog-comment {
  padding: 12px 0;
  border-bottom: 1px solid #eee;
}

.dialog-comment-header {
  display: flex;
  justify-content: space-between;
  margin-bottom: 6px;
}

.dialog-comment-author { font-weight: 500; }

.dialog-comment-time { font-size: 12px; color: #999; }

.dialog-comment-text { margin: 0 0 8px; color: #333; }

.own-comment-tag { font-size: 12px; color: #999; }

.delete-warning { color: #666; margin-bottom: 16px; }

@media (max-width: 768px) {
  .post-item-header { flex-direction: column; }
  .post-item-actions { flex-wrap: wrap; }
}
</style>
