<template>
  <div class="panel-card source-sidebar" :class="{ collapsed }">
    <div class="source-head">
      <div v-if="!collapsed">
        <h3>知识命中</h3>
        <p>仅展示当前回答命中的知识来源</p>
      </div>
      <el-button circle @click="$emit('toggle')">{{ collapsed ? '<' : '>' }}</el-button>
    </div>
    <template v-if="!collapsed">
      <div v-if="sources.length" class="source-scroll">
        <div v-for="item in sources" :key="item.sourceId" class="source-panel" @click="$emit('show-source', item)">
          <div class="source-top">
            <el-tag size="small">{{ item.category }}</el-tag>
            <span>Score {{ item.score }}</span>
          </div>
          <strong>{{ item.title }}</strong>
          <p v-html="highlightSnippet(item.snippet, item.matchedKeywords)"></p>
          <div class="match-list">
            <span v-for="keyword in item.matchedKeywords" :key="keyword">{{ keyword }}</span>
          </div>
          <div class="source-bottom">
            <span>{{ item.type }}</span>
            <span>第 {{ item.page || '-' }} 页</span>
          </div>
          <div class="score-tip">{{ item.scoreDetail }}</div>
        </div>
      </div>
      <div v-else class="empty-tip">当前回答没有命中任何启用中的知识文档，因此这里不会展示来源。</div>
    </template>
  </div>
</template>

<script setup>
const props = defineProps({ collapsed: Boolean, sources: { type: Array, default: () => [] } })
defineEmits(['toggle', 'show-source'])

function escapeHtml(text = '') {
  return text
    .replaceAll('&', '&amp;')
    .replaceAll('<', '&lt;')
    .replaceAll('>', '&gt;')
}

function highlightSnippet(text, keywords = []) {
  let html = escapeHtml(text || '')
  const ordered = [...new Set(keywords)].sort((a, b) => b.length - a.length)
  for (const keyword of ordered) {
    if (!keyword) continue
    const escaped = keyword.replace(/[.*+?^${}()|[\]\\]/g, '\\$&')
    html = html.replace(new RegExp(escaped, 'gi'), (match) => `<mark>${match}</mark>`)
  }
  return html
}
</script>

<style scoped>
.source-sidebar { width: 320px; flex-shrink: 0; padding: 18px; }
.source-sidebar.collapsed { width: 72px; padding-inline: 10px; }
.source-head { display: flex; justify-content: space-between; }
.source-head h3, .source-head p { margin: 0; }
.source-head p { margin-top: 6px; color: var(--text-secondary); font-size: 13px; }
.source-scroll { display: flex; flex-direction: column; gap: 12px; max-height: calc(100vh - 250px); overflow: auto; margin-top: 16px; }
.source-panel { padding: 16px; border-radius: 18px; background: var(--bg-input); cursor: pointer; }
.source-top, .source-bottom { display: flex; justify-content: space-between; color: var(--text-tertiary); font-size: 12px; }
.source-panel strong { display: block; margin: 10px 0 8px; }
.source-panel p { margin: 0 0 10px; color: var(--text-secondary); line-height: 1.7; }
.source-panel :deep(mark) {
  padding: 0 2px;
  border-radius: 4px;
  background: rgba(47, 107, 255, 0.14);
  color: var(--text-primary);
}
.match-list { display: flex; flex-wrap: wrap; gap: 8px; margin-bottom: 10px; }
.match-list span { padding: 4px 8px; border-radius: 999px; font-size: 12px; color: var(--primary); background: var(--primary-soft); }
.score-tip { margin-top: 10px; color: var(--text-tertiary); font-size: 12px; }
.empty-tip { margin-top: 20px; padding: 16px; border-radius: 18px; color: var(--text-secondary); background: var(--bg-input); }
</style>
