<template>
  <div class="panel-card sidebar" :class="{ collapsed }">
    <div class="sidebar-top">
      <div v-if="!collapsed"><h3>会话空间</h3><p>多会话管理与历史检索</p></div>
      <el-button circle @click="$emit('toggle')">{{ collapsed ? '>' : '<' }}</el-button>
    </div>
    <template v-if="!collapsed">
      <el-button type="primary" class="new-btn" @click="$emit('create')">新建会话</el-button>
      <el-input :model-value="keyword" placeholder="搜索会话标题" clearable @input="$emit('search', $event)" />
      <div v-if="loading" class="skeleton-list"><div v-for="i in 6" :key="i" class="skeleton-block item"></div></div>
      <div v-else class="group-list">
        <div v-for="group in groups" :key="group.key" class="group-section">
          <div class="group-label">{{ group.label }}</div>
          <div v-for="item in group.items" :key="item.id" class="conv-item" :class="{ active: item.id === activeId }" @click="$emit('select', item.id)">
            <div class="title-row"><strong>{{ item.title }}</strong><div>{{ item.pinned ? 'P' : '' }}{{ item.favorite ? 'F' : '' }}</div></div>
            <div class="meta-row"><span>{{ item.messageCount ?? item.messages?.length ?? 0 }} 条消息</span><span>{{ item.model }}</span></div>
            <div class="actions">
              <el-button link size="small" @click.stop="$emit('rename', item)">重命名</el-button>
              <el-button link size="small" @click.stop="$emit('pin', item.id)">{{ item.pinned ? '取消置顶' : '置顶' }}</el-button>
              <el-button link size="small" @click.stop="$emit('favorite', item.id)">{{ item.favorite ? '取消收藏' : '收藏' }}</el-button>
              <el-button link size="small" type="danger" @click.stop="$emit('delete', item.id)">删除</el-button>
            </div>
          </div>
        </div>
        <div v-if="!groups.length" class="empty-search">没有匹配到会话。</div>
      </div>
    </template>
  </div>
</template>

<script setup>
defineProps({ collapsed: Boolean, loading: Boolean, groups: { type: Array, default: () => [] }, activeId: [String, Number], keyword: String })
defineEmits(['toggle', 'create', 'search', 'select', 'rename', 'pin', 'delete', 'favorite'])
</script>

<style scoped>
.sidebar { width: 320px; flex-shrink: 0; padding: 18px; }
.sidebar.collapsed { width: 72px; padding-inline: 10px; }
.sidebar-top { display: flex; justify-content: space-between; gap: 10px; margin-bottom: 16px; }
.sidebar-top h3, .sidebar-top p { margin: 0; }
.sidebar-top p { margin-top: 6px; color: var(--text-secondary); font-size: 13px; }
.new-btn { width: 100%; margin-bottom: 14px; }
.group-list { margin-top: 14px; max-height: calc(100vh - 270px); overflow: auto; padding-right: 6px; }
.group-section + .group-section { margin-top: 18px; }
.group-label { margin-bottom: 10px; font-size: 12px; color: var(--text-tertiary); }
.conv-item { padding: 14px; border-radius: 18px; background: var(--bg-input); cursor: pointer; }
.conv-item + .conv-item { margin-top: 10px; }
.conv-item.active { background: var(--primary-soft); }
.title-row, .meta-row, .actions { display: flex; justify-content: space-between; gap: 10px; }
.title-row strong { overflow: hidden; text-overflow: ellipsis; white-space: nowrap; }
.meta-row { margin-top: 8px; font-size: 12px; color: var(--text-tertiary); }
.actions { margin-top: 8px; flex-wrap: wrap; justify-content: flex-start; }
.item { height: 90px; }
.item + .item { margin-top: 10px; }
.empty-search { padding: 18px; border-radius: 18px; color: var(--text-secondary); background: var(--bg-input); }
</style>
