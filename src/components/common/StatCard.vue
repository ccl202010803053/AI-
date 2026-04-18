<template>
  <div class="panel-card stat-card">
    <div class="meta">{{ label }}</div>
    <div class="value">{{ value }}</div>
    <div class="sub">{{ sub }}</div>
  </div>
</template>

<script setup>
defineProps({ label: String, value: [String, Number], sub: String })
</script>

<style scoped>
.stat-card { padding: 20px; }
.meta { color: var(--text-secondary); font-size: 13px; }
.value { margin: 10px 0 6px; font-size: 30px; font-weight: 700; }
.sub { color: var(--text-tertiary); font-size: 12px; }
</style>
