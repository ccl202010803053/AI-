<template>
  <el-button circle class="theme-toggle" @click="appStore.toggleTheme()" :title="appStore.theme === 'light' ? '切换深色模式' : '切换浅色模式'">
    <el-icon :size="18">
      <component :is="appStore.theme === 'light' ? Moon : Sunny" />
    </el-icon>
  </el-button>
</template>

<script setup>
import { Moon, Sunny } from '@element-plus/icons-vue'
import { useAppStore } from '@/stores/app'

const appStore = useAppStore()
</script>

<style scoped>
.theme-toggle {
  width: 42px;
  height: 42px;
  font-size: 18px;
  color: var(--text-primary);
  border: 1px solid var(--border-color);
  background: linear-gradient(180deg, var(--bg-panel), var(--bg-input));
  box-shadow: 0 10px 24px rgba(15, 23, 42, 0.08);
}
</style>
