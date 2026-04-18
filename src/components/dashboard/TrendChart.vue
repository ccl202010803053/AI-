<template>
  <div class="panel-card chart-card">
    <div class="section-title">
      <div><h3>近 7 日提问趋势</h3><p class="text-secondary">观察近期问答活跃度</p></div>
    </div>
    <div class="bars">
      <div v-for="item in data" :key="item.date" class="bar-item">
        <div class="bar-wrap"><div class="bar" :style="{ height: `${(item.value / maxValue) * 180}px` }"></div></div>
        <strong>{{ item.value }}</strong>
        <span>{{ item.date }}</span>
      </div>
    </div>
  </div>
</template>

<script setup>
import { computed } from 'vue'
const props = defineProps({ data: { type: Array, default: () => [] } })
const maxValue = computed(() => Math.max(...props.data.map((item) => item.value), 1))
</script>

<style scoped>
.chart-card { padding: 22px; }
.bars { display: flex; align-items: end; gap: 12px; height: 240px; }
.bar-item { flex: 1; text-align: center; }
.bar-wrap { height: 190px; display: flex; align-items: end; justify-content: center; }
.bar { width: 100%; max-width: 50px; border-radius: 18px 18px 8px 8px; background: linear-gradient(180deg, #2f6bff, #20b26b); }
strong, span { display: block; }
strong { margin-top: 10px; }
span { margin-top: 4px; color: var(--text-tertiary); font-size: 12px; }
</style>
