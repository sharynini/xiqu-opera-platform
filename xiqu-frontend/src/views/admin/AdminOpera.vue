<template>
  <div class="admin-section">
    <div class="section-head">
      <h2 class="section-title">剧目管理</h2>
      <div class="head-actions">
        <el-input
          v-model="keyword"
          placeholder="搜索剧目名称/剧种"
          clearable
          class="search-input"
          @keyup.enter="loadList"
          @clear="loadList"
        />
        <el-button type="primary" @click="loadList">搜索</el-button>
        <el-button type="success" @click="openCreate">新增剧目</el-button>
      </div>
    </div>

    <el-table :data="list" v-loading="loading" border stripe class="admin-table">
      <el-table-column prop="id" label="ID" width="70" />
      <el-table-column prop="name" label="剧目名称" min-width="140" />
      <el-table-column prop="category" label="剧种" width="100" />
      <el-table-column prop="era" label="年代" width="100" />
      <el-table-column prop="author" label="作者" width="120" />
      <el-table-column prop="viewCount" label="浏览" width="80" />
      <el-table-column label="状态" width="90">
        <template #default="{ row }">
          <el-tag :type="row.status === 1 ? 'success' : 'info'" size="small">
            {{ row.status === 1 ? '已上架' : '已下架' }}
          </el-tag>
        </template>
      </el-table-column>
      <el-table-column label="操作" width="230" fixed="right">
        <template #default="{ row }">
          <el-button size="small" @click="openEdit(row)">编辑</el-button>
          <el-button size="small" type="warning" @click="toggleStatus(row)">
            {{ row.status === 1 ? '下架' : '上架' }}
          </el-button>
          <el-button size="small" type="danger" @click="removeOpera(row)">删除</el-button>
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

    <!-- 新增/编辑对话框 -->
    <el-dialog v-model="dialogVisible" :title="form.id ? '编辑剧目' : '新增剧目'" width="680px">
      <el-form :model="form" label-width="90px">
        <el-form-item label="剧目名称" required>
          <el-input v-model="form.name" placeholder="如：霸王别姬" maxlength="100" />
        </el-form-item>
        <el-form-item label="剧种" required>
          <el-input v-model="form.category" placeholder="如：京剧、昆曲、越剧" maxlength="50" />
        </el-form-item>
        <el-form-item label="年代">
          <el-input v-model="form.era" maxlength="50" />
        </el-form-item>
        <el-form-item label="作者">
          <el-input v-model="form.author" maxlength="100" />
        </el-form-item>
        <el-form-item label="时长(分钟)">
          <el-input-number v-model="form.duration" :min="0" :max="1000" />
        </el-form-item>
        <el-form-item label="图片地址">
          <el-input v-model="form.imageUrl" placeholder="https://..." maxlength="500" />
        </el-form-item>
        <el-form-item label="剧情简介">
          <el-input v-model="form.synopsis" type="textarea" :rows="4" />
        </el-form-item>
        <el-form-item label="资料来源">
          <el-input v-model="form.source" placeholder="剧情、唱词等内容的出处，如：《中国戏曲剧种大辞典》" maxlength="500" />
        </el-form-item>
        <el-form-item label="经典台词">
          <el-input v-model="form.classicLines" type="textarea" :rows="3" placeholder="多句可用换行分隔" />
        </el-form-item>
        <el-form-item label="主要角色">
          <el-input v-model="form.mainCharacters" type="textarea" :rows="3" placeholder="格式：角色名：描述；角色名：描述" />
        </el-form-item>
        <el-form-item label="状态">
          <el-switch v-model="form.status" :active-value="1" :inactive-value="0" active-text="上架" inactive-text="下架" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="dialogVisible = false">取消</el-button>
        <el-button type="primary" :loading="saving" @click="save">保存</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script>
export default {
  name: 'AdminOpera',
  data() {
    return {
      list: [],
      loading: false,
      keyword: '',
      page: 1,
      size: 10,
      total: 0,
      dialogVisible: false,
      saving: false,
      form: this.emptyForm()
    }
  },
  mounted() {
    this.loadList()
  },
  methods: {
    emptyForm() {
      return {
        id: null,
        name: '',
        category: '',
        era: '',
        author: '',
        duration: null,
        imageUrl: '',
        synopsis: '',
        source: '',
        classicLines: '',
        mainCharacters: '',
        status: 1
      }
    },
    async loadList() {
      this.loading = true
      try {
        const res = await this.$axios.get('/admin/opera/list', {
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
    openCreate() {
      this.form = this.emptyForm()
      this.dialogVisible = true
    },
    openEdit(row) {
      this.form = { ...this.emptyForm(), ...row }
      this.dialogVisible = true
    },
    async save() {
      if (!this.form.name || !this.form.category) {
        this.$message.warning('剧目名称与剧种必填')
        return
      }
      this.saving = true
      try {
        const res = await this.$axios.post('/admin/opera', this.form)
        if (res.data.success) {
          this.$message.success('保存成功')
          this.dialogVisible = false
          this.loadList()
        } else {
          this.$message.error(res.data.message || '保存失败')
        }
      } catch (e) {
        this.$message.error(e.response?.data?.message || '保存失败')
      } finally {
        this.saving = false
      }
    },
    async toggleStatus(row) {
      const next = row.status === 1 ? 0 : 1
      try {
        const res = await this.$axios.put(`/admin/opera/${row.id}/status`, null, { params: { status: next } })
        if (res.data.success) {
          this.$message.success(next === 1 ? '已上架' : '已下架')
          this.loadList()
        }
      } catch (e) {
        this.$message.error(e.response?.data?.message || '操作失败')
      }
    },
    async removeOpera(row) {
      try {
        await this.$confirm(`确认删除剧目「${row.name}」？删除后不可恢复`, '提示', { type: 'warning' })
      } catch {
        return
      }
      try {
        const res = await this.$axios.delete(`/admin/opera/${row.id}`)
        if (res.data.success) {
          this.$message.success('已删除')
          this.loadList()
        }
      } catch (e) {
        this.$message.error(e.response?.data?.message || '删除失败')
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
