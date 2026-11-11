<template>
  <div class="admin-section">
    <div class="section-head">
      <h2 class="section-title">帖子管理</h2>
      <div class="head-actions">
        <el-input
          v-model="keyword"
          placeholder="搜索标题/内容"
          clearable
          class="search-input"
          @keyup.enter="loadList"
          @clear="loadList"
        />
        <el-button type="primary" @click="loadList">搜索</el-button>
      </div>
    </div>

    <el-table :data="list" v-loading="loading" border stripe class="admin-table">
      <el-table-column prop="id" label="ID" width="70" />
      <el-table-column prop="title" label="标题" min-width="180" />
      <el-table-column prop="username" label="作者" width="130" />
      <el-table-column prop="category" label="分类" width="110" />
      <el-table-column prop="viewCount" label="浏览" width="80" />
      <el-table-column prop="likeCount" label="点赞" width="80" />
      <el-table-column label="状态" width="90">
        <template #default="{ row }">
          <el-tag :type="row.status === 1 ? 'success' : 'info'" size="small">
            {{ row.status === 1 ? '正常' : '已下架' }}
          </el-tag>
        </template>
      </el-table-column>
      <el-table-column label="操作" width="200" fixed="right">
        <template #default="{ row }">
          <el-button size="small" @click="viewPost(row)">查看</el-button>
          <el-button
            size="small"
            :type="row.status === 1 ? 'warning' : 'success'"
            @click="toggleStatus(row)"
          >
            {{ row.status === 1 ? '下架' : '上架' }}
          </el-button>
        </template>
      </el-table-column>
    </el-table>

    <div class="pagination-wrapper">
      <el-pagination
        v-model:current-page="page"
        :page-size="size"
        :total="total"
        layout="prev, pager, next, total"
        background
        @current-change="loadList"
      />
    </div>

    <el-dialog v-model="previewVisible" :title="current?.title || '帖子内容'" width="640px">
      <div class="preview-meta">
        <span>作者：{{ current?.username }}</span>
        <span>发布时间：{{ current?.createdAt }}</span>
      </div>
      <p class="preview-content">{{ current?.content }}</p>
    </el-dialog>
  </div>
</template>

<script>
export default {
  name: 'AdminPost',
  data() {
    return {
      list: [],
      loading: false,
      keyword: '',
      page: 1,
      size: 10,
      total: 0,
      previewVisible: false,
      current: null
    }
  },
  mounted() {
    this.loadList()
  },
  methods: {
    async loadList() {
      this.loading = true
      try {
        const res = await this.$axios.get('/admin/post/list', {
          params: { page: this.page, size: this.size, keyword: this.keyword || undefined }
        })
        if (res.data.success) {
          this.list = res.data.data.list || []
          this.total = res.data.data.total || 0
        }
      } catch (e) {
        this.$message.error(e.response?.data?.message || '加载失败')
      } finally {
        this.loading = false
      }
    },
    viewPost(row) {
      this.current = row
      this.previewVisible = true
    },
    async toggleStatus(row) {
      const next = row.status === 1 ? 0 : 1
      const action = next === 1 ? '上架' : '下架'
      try {
        await this.$confirm(`确认${action}帖子「${row.title}」？`, '提示', { type: 'warning' })
      } catch {
        return
      }
      try {
        const res = await this.$axios.put(`/admin/post/${row.id}/status`, null, { params: { status: next } })
        if (res.data.success) {
          this.$message.success(`已${action}`)
          this.loadList()
        }
      } catch (e) {
        this.$message.error(e.response?.data?.message || '操作失败')
      }
    }
  }
}
</script>

<style scoped>
.admin-section { background: #fff; border-radius: 12px; padding: 24px; }
.section-head { display: flex; justify-content: space-between; align-items: center; gap: 16px; margin-bottom: 20px; flex-wrap: wrap; }
.section-title { margin: 0; font-size: 20px; color: var(--xiqu-red, #C62D2D); font-family: 'STKaiti', 'KaiTi', serif; letter-spacing: 3px; }
.head-actions { display: flex; align-items: center; gap: 10px; flex-wrap: wrap; }
.search-input { width: 220px; }
.pagination-wrapper { display: flex; justify-content: flex-end; margin-top: 20px; }
.preview-meta { display: flex; gap: 24px; font-size: 13px; color: #888; margin-bottom: 14px; }
.preview-content { line-height: 1.9; color: #333; white-space: pre-wrap; margin: 0; }
</style>
