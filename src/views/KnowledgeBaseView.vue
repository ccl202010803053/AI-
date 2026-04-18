<template>
  <div class="kb-page">
    <div class="panel-card toolbar">
      <el-input v-model="filters.keyword" placeholder="搜索文档名称、描述或正文" clearable @input="handleFilterChange" />
      <el-select v-model="filters.category" clearable placeholder="分类筛选" @change="handleFilterChange">
        <el-option v-for="item in kbStore.categories" :key="item" :label="item" :value="item" />
      </el-select>
      <el-select v-model="filters.status" clearable placeholder="状态筛选" @change="handleFilterChange">
        <el-option label="可用" value="available" />
        <el-option label="解析中" value="processing" />
        <el-option label="失败" value="failed" />
      </el-select>
      <el-button type="primary" @click="uploadVisible = true">上传文档</el-button>
    </div>
    <div class="panel-card table-wrap">
      <template v-if="kbStore.list.length">
        <el-table :data="kbStore.list" v-loading="kbStore.loading">
          <el-table-column prop="name" label="文档名称" min-width="260" />
          <el-table-column prop="category" label="分类" width="120" />
          <el-table-column label="类型" width="100">
            <template #default="{ row }">
              <el-tag effect="plain">{{ row.type }}</el-tag>
            </template>
          </el-table-column>
          <el-table-column label="状态" width="120">
            <template #default="{ row }">
              <el-tag :type="statusMap[row.status]?.type || 'info'">{{ statusMap[row.status]?.text || row.status }}</el-tag>
            </template>
          </el-table-column>
          <el-table-column label="启用" width="90">
            <template #default="{ row }">
              <el-switch :model-value="row.enabled" @change="() => toggleEnabled(row)" />
            </template>
          </el-table-column>
          <el-table-column prop="chunkCount" label="切片数" width="90" />
          <el-table-column prop="hitCount" label="命中次数" width="100" />
          <el-table-column prop="uploadTime" label="上传时间" width="180" />
          <el-table-column label="操作" width="260" fixed="right">
            <template #default="{ row }">
              <el-button link type="primary" @click="openDetail(row.id)">查看详情</el-button>
              <el-button link @click="handleRebuild(row.id)">重建切片</el-button>
              <el-button link type="danger" @click="handleRemove(row.id)">删除</el-button>
            </template>
          </el-table-column>
        </el-table>
        <div class="pagination">
          <el-pagination
            background
            layout="prev, pager, next"
            :current-page="filters.page"
            :page-size="filters.pageSize"
            :total="kbStore.total"
            @current-change="changePage"
          />
        </div>
      </template>
      <EmptyState
        v-else
        icon="📚"
        title="暂无符合条件的知识文档"
        description="可以调整筛选条件，或上传一份新资料开始构建知识库。"
      />
    </div>
    <UploadDialog v-model="uploadVisible" :categories="kbStore.categories" @submit="handleUpload" />
    <DocumentDetailDrawer
      v-model="detailVisible"
      :document="kbStore.activeDocument"
      @rebuild="handleRebuild"
      @toggle-enabled="toggleEnabled"
    />
  </div>
</template>

<script setup>
import { onMounted, reactive, ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { useKbStore } from '@/stores/kb'
import EmptyState from '@/components/common/EmptyState.vue'
import UploadDialog from '@/components/kb/UploadDialog.vue'
import DocumentDetailDrawer from '@/components/kb/DocumentDetailDrawer.vue'

const kbStore = useKbStore()
const uploadVisible = ref(false)
const detailVisible = ref(false)
const filters = reactive({ keyword: '', category: '', status: '', page: 1, pageSize: 8 })
const statusMap = {
  available: { type: 'success', text: '可用' },
  processing: { type: 'warning', text: '解析中' },
  failed: { type: 'danger', text: '失败' }
}

function handleFilterChange() {
  kbStore.fetchDocuments({ ...filters, page: 1 })
}

function changePage(page) {
  filters.page = page
  kbStore.fetchDocuments({ ...filters })
}

async function openDetail(id) {
  await kbStore.fetchDocumentDetail(id)
  detailVisible.value = true
}

async function handleUpload(payload) {
  const result = await kbStore.uploadDocument({
    ...payload,
    category: payload.category || kbStore.categories[0] || '产品手册'
  })
  if (result.status === 'failed') {
    ElMessage.warning(result.parseError || '文档上传成功，但解析失败')
  } else {
    ElMessage.success('文档已上传并完成解析')
  }
}

async function handleRebuild(id) {
  const targetId = typeof id === 'object' ? id.id : id
  const result = await kbStore.rebuildDocument(targetId)
  if (result.status === 'failed') {
    ElMessage.warning(result.parseError || '重建切片失败')
  } else {
    ElMessage.success('文档已重新解析并重建切片')
  }
  if (detailVisible.value) {
    await kbStore.fetchDocumentDetail(targetId)
  }
}

async function toggleEnabled(row) {
  const target = typeof row === 'object' ? row : kbStore.list.find((item) => String(item.id) === String(row))
  if (!target) return
  const result = await kbStore.updateDocumentEnabled(target.id, !target.enabled)
  ElMessage.success(result.enabled ? '文档已启用' : '文档已停用')
  if (detailVisible.value && kbStore.activeDocument?.id === target.id) {
    await kbStore.fetchDocumentDetail(target.id)
  }
}

async function handleRemove(id) {
  try {
    await ElMessageBox.confirm('删除后无法恢复，是否继续？', '删除确认', { type: 'warning' })
    await kbStore.removeDocument(id)
    ElMessage.success('文档已删除')
  } catch (error) {
    return
  }
}

onMounted(() => {
  kbStore.fetchDocuments()
})
</script>

<style scoped>
.kb-page { display: flex; flex-direction: column; gap: 18px; }
.toolbar { display: grid; grid-template-columns: 1.4fr 180px 180px 120px; gap: 14px; padding: 18px; }
.table-wrap { padding: 18px; }
.pagination { display: flex; justify-content: flex-end; padding-top: 16px; }
</style>
