<template>
  <div class="panel-card donut-card">
    <div class="section-title">
      <div><h3>知识库分类分布</h3><p class="text-secondary">当前知识资产结构</p></div>
    </div>
    <div class="donut-wrap">
      <div class="donut" :style="{ background: gradient }"><div class="inner">{{ total }}</div></div>
      <div class="legend">
        <div v-for="(item, index) in data" :key="item.category" class="legend-item">
          <div class="mark" :style="{ background: colors[index % colors.length] }"></div>
          <span>{{ item.category }}</span>
          <strong>{{ item.count }}</strong>
        </div>
      </div>
    </div>
  </div>
</template>

<script setup>
import { computed } from 'vue'
const props = defineProps({ data: { type: Array, default: () => [] } })
const colors = ['#2f6bff', '#20b26b', '#ff8a3d', '#8b5cf6', '#06b6d4']
const total = computed(() => props.data.reduce((sum, item) => sum + item.count, 0))
const gradient = computed(() => {
  let current = 0
  return `conic-gradient(${props.data.map((item, index) => {
    const start = current
    current += (item.count / (total.value || 1)) * 100
    return `${colors[index % colors.length]} ${start}% ${current}%`
  }).join(',')})`
})
</script>

<style scoped>
.donut-card { padding: 22px; }
.donut-wrap { display: flex; align-items: center; gap: 24px; }
.donut { width: 190px; height: 190px; border-radius: 50%; position: relative; }
.inner { position: absolute; inset: 28px; display: grid; place-items: center; border-radius: 50%; background: var(--bg-panel); font-size: 28px; font-weight: 700; }
.legend { flex: 1; display: flex; flex-direction: column; gap: 12px; }
.legend-item { display: grid; grid-template-columns: 10px 1fr auto; gap: 10px; align-items: center; }
.mark { width: 10px; height: 10px; border-radius: 50%; }
</style>
