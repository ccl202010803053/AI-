<template>
  <div class="panel-card composer">
    <div class="chip-list prompts">
      <div v-for="item in promptTemplates" :key="item" class="tag-chip" @click="$emit('apply-template', item)">{{ item }}</div>
    </div>
    <textarea ref="textareaRef" v-model="text" class="composer-input" rows="1" placeholder="输入问题，Enter 发送，Shift + Enter 换行" @input="resize" @keydown="handleKeydown" />
    <div class="composer-actions">
      <el-select v-model="currentModel" class="model-select">
        <el-option v-for="item in models" :key="item" :label="item" :value="item" />
      </el-select>
      <div class="action-right">
        <el-button @click="clearInput">清空</el-button>
        <el-button v-if="generating" type="danger" plain @click="$emit('stop')">停止生成</el-button>
        <el-button type="primary" :disabled="!text.trim() || generating" @click="submit">发送</el-button>
      </div>
    </div>
  </div>
</template>

<script setup>
import { nextTick, ref, watch } from 'vue'
const props = defineProps({ models: { type: Array, default: () => [] }, modelValue: String, generating: Boolean, promptTemplates: { type: Array, default: () => [] }, autofocusKey: Number })
const emit = defineEmits(['submit', 'update:modelValue', 'stop', 'apply-template'])
const text = ref('')
const currentModel = ref(props.modelValue)
const textareaRef = ref(null)
watch(() => props.modelValue, (value) => { currentModel.value = value }, { immediate: true })
watch(() => props.autofocusKey, async () => { await nextTick(); textareaRef.value?.focus() })
watch(currentModel, (value) => emit('update:modelValue', value))
function resize() {
  const el = textareaRef.value
  if (!el) return
  el.style.height = 'auto'
  el.style.height = `${Math.min(el.scrollHeight, 220)}px`
}
function submit() {
  if (!text.value.trim()) return
  emit('submit', { text: text.value, model: currentModel.value })
  text.value = ''
  resize()
}
function clearInput() {
  text.value = ''
  resize()
}
function handleKeydown(event) {
  if (event.key === 'Enter' && !event.shiftKey) {
    event.preventDefault()
    submit()
  }
}
</script>

<style scoped>
.composer { padding: 16px; box-shadow: none; }
.prompts { margin-bottom: 12px; }
.composer-input {
  width: 100%;
  min-height: 56px;
  max-height: 220px;
  padding: 16px 18px;
  resize: none;
  border: 0;
  outline: none;
  border-radius: 18px;
  background: var(--bg-input);
  color: var(--text-primary);
  line-height: 1.85;
  font-size: 16px;
  font-weight: 600;
  letter-spacing: 0.01em;
}
.composer-input::placeholder {
  color: var(--text-secondary);
  font-weight: 600;
}
.composer-actions { display: flex; align-items: center; justify-content: space-between; margin-top: 12px; }
.model-select { width: 220px; }
.action-right { display: flex; gap: 10px; }
</style>
