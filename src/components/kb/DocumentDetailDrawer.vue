<template>
  <el-drawer v-model="visible" size="620px" :title="document?.name || '文档详情'">
    <template v-if="document">
      <div class="panel-card doc-meta">
        <div class="tag-row">
          <el-tag>{{ document.category }}</el-tag>
          <el-tag type="info">{{ document.type }}</el-tag>
          <el-tag :type="statusMap[document.status]?.type || 'info'">{{ statusMap[document.status]?.text || document.status }}</el-tag>
          <el-tag :type="document.enabled ? 'success' : 'warning'">{{ document.enabled ? '已启用' : '已停用' }}</el-tag>
        </div>
        <div class="meta-line">命中次数 {{ document.hitCount }} · 切片 {{ document.chunkCount }} · {{ document.size }}</div>
        <p>{{ document.description }}</p>
        <div class="actions">
          <el-button @click="$emit('toggle-enabled', document)">{{ document.enabled ? '停用文档' : '启用文档' }}</el-button>
          <el-button type="primary" plain @click="$emit('rebuild', document.id)">重新解析 / 重建切片</el-button>
        </div>
        <div v-if="document.parseError" class="error-box">{{ document.parseError }}</div>
        <div v-if="document.rawContent" class="raw-preview">
          <strong>正文预览</strong>
          <p>{{ document.rawContent.slice(0, 240) }}{{ document.rawContent.length > 240 ? '...' : '' }}</p>
        </div>
      </div>
      <div class="section-title doc-section">
        <div>
          <h4>切片预览</h4>
          <p class="text-secondary">这些切片会参与关键词召回与来源追踪。</p>
        </div>
      </div>
      <div class="chunk-list">
        <div v-for="chunk in document.chunks" :key="chunk.id" class="panel-card chunk-card">
          <div class="chunk-head"><strong>{{ chunk.title }}</strong><span>第 {{ chunk.page }} 段</span></div>
          <p>{{ chunk.content }}</p>
        </div>
      </div>
    </template>
  </el-drawer>
</template>

<script setup>
import { ref, watch } from 'vue'

const props = defineProps({ modelValue: Boolean, document: Object })
const emit = defineEmits(['update:modelValue', 'rebuild', 'toggle-enabled'])
const visible = ref(false)
const statusMap = {
  available: { type: 'success', text: '可用' },
  processing: { type: 'warning', text: '解析中' },
  failed: { type: 'danger', text: '失败' }
}

watch(() => props.modelValue, (value) => {
  visible.value = value
}, { immediate: true })

watch(visible, (value) => emit('update:modelValue', value))
</script>

<style scoped>
.doc-meta { padding: 18px; }
.tag-row { display: flex; flex-wrap: wrap; gap: 8px; }
.meta-line { margin-top: 14px; color: var(--text-secondary); }
.doc-meta p { margin: 10px 0 0; color: var(--text-secondary); line-height: 1.7; }
.actions { display: flex; gap: 10px; margin-top: 14px; }
.error-box { margin-top: 14px; padding: 12px 14px; border-radius: 14px; color: #b42318; background: #fef3f2; }
.raw-preview { margin-top: 14px; padding-top: 14px; border-top: 1px solid var(--border-color); }
.doc-section { margin-top: 18px; }
.chunk-list { display: flex; flex-direction: column; gap: 14px; }
.chunk-card { padding: 18px; }
.chunk-head { display: flex; justify-content: space-between; }
.chunk-card p { margin: 10px 0 0; color: var(--text-secondary); line-height: 1.8; }
</style>
