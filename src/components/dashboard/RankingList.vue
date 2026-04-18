<template>
  <div class="panel-card rank-card">
    <div class="section-title">
      <div><h3>{{ title }}</h3><p class="text-secondary">{{ subtitle }}</p></div>
    </div>
    <div class="rank-list">
      <div v-for="(item, index) in data" :key="index" class="rank-item">
        <div class="index">{{ index + 1 }}</div>
        <div class="main">
          <strong>{{ item.name || item.title }}</strong>
          <span>{{ item.category || '热门问题' }}</span>
        </div>
        <div class="value">{{ item.hitCount || item.count }}</div>
      </div>
    </div>
  </div>
</template>

<script setup>
defineProps({ title: String, subtitle: String, data: { type: Array, default: () => [] } })
</script>

<style scoped>
.rank-card { padding: 22px; }
.rank-list { display: flex; flex-direction: column; gap: 12px; }
.rank-item { display: flex; align-items: center; gap: 14px; padding: 14px; border-radius: 18px; background: var(--bg-input); }
.index { width: 34px; height: 34px; display: grid; place-items: center; border-radius: 12px; background: var(--primary-soft); color: var(--primary); font-weight: 700; }
.main { flex: 1; }
.main span { display: block; margin-top: 4px; font-size: 12px; color: var(--text-tertiary); }
.value { font-weight: 700; }
</style>
