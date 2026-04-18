<template>
  <div class="empty-wrap">
    <div class="icon">{{ icon }}</div>
    <h3>{{ title }}</h3>
    <p>{{ description }}</p>
    <slot />
  </div>
</template>

<script setup>
defineProps({
  icon: { type: String, default: '◌' },
  title: { type: String, default: '暂无内容' },
  description: { type: String, default: '换个关键词试试，或者从左侧新建内容。' }
})
</script>

<style scoped>
.icon { width: 64px; height: 64px; margin: 0 auto 16px; display: grid; place-items: center; border-radius: 20px; background: var(--bg-soft); color: var(--primary); font-size: 28px; }
h3 { margin: 0 0 8px; }
p { margin: 0; color: var(--text-secondary); }
</style>
