<template>
  <div class="admin-section">
    <div class="section-head">
      <h2 class="section-title">用户管理</h2>
      <div class="head-actions">
        <el-input
          v-model="keyword"
          placeholder="搜索用户名/邮箱"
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
      <el-table-column prop="username" label="用户名" min-width="130" />
      <el-table-column prop="nickname" label="昵称" min-width="120" />
      <el-table-column prop="email" label="邮箱" min-width="180" />
      <el-table-column label="角色" width="100">
        <template #default="{ row }">
          <el-tag :type="row.role === 'admin' ? 'danger' : 'info'" size="small">
            {{ row.role === 'admin' ? '管理员' : '普通用户' }}
          </el-tag>
        </template>
      </el-table-column>
      <el-table-column label="状态" width="90">
        <template #default="{ row }">
          <el-tag :type="row.status === 1 ? 'success' : 'danger'" size="small">
            {{ row.status === 1 ? '正常' : '已禁用' }}
          </el-tag>
        </template>
      </el-table-column>
      <el-table-column prop="createdAt" label="注册时间" min-width="170" />
      <el-table-column label="操作" width="120" fixed="right">
        <template #default="{ row }">
          <el-button
            size="small"
            :type="row.status === 1 ? 'danger' : 'success'"
            :disabled="row.role === 'admin'"
            @click="toggleStatus(row)"
          >
            {{ row.status === 1 ? '禁用' : '启用' }}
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
  </div>
</template>

<script>
export default {
  name: 'AdminUser',
  data() {
    return {
      list: [],
      loading: false,
      keyword: '',
      page: 1,
      size: 10,
      total: 0
    }
  },
  mounted() {
    this.loadList()
  },
  methods: {
    async loadList() {
      this.loading = true
      try {
        const res = await this.$axios.get('/admin/user/list', {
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
    async toggleStatus(row) {
      const next = row.status === 1 ? 0 : 1
      const action = next === 1 ? '启用' : '禁用'
      try {
        await this.$confirm(`确认${action}用户「${row.username}」？`, '提示', { type: 'warning' })
      } catch {
        return
      }
      try {
        const res = await this.$axios.put(`/admin/user/${row.id}/status`, null, { params: { status: next } })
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
</style>
