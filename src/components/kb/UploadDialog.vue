<template>
  <el-dialog v-model="visible" title="上传知识文档" width="560px">
    <el-form label-position="top" :model="form">
      <el-form-item label="文档名称"><el-input v-model="form.name" placeholder="例如：实施手册-v2.md" /></el-form-item>
      <el-form-item label="文档分类">
        <el-select v-model="form.category" placeholder="请选择分类">
          <el-option v-for="item in categories" :key="item" :label="item" :value="item" />
        </el-select>
      </el-form-item>
      <el-form-item label="文件类型">
        <el-radio-group v-model="form.type">
          <el-radio-button label="PDF" />
          <el-radio-button label="DOCX" />
          <el-radio-button label="TXT" />
          <el-radio-button label="MD" />
        </el-radio-group>
      </el-form-item>
      <el-form-item label="上传文件">
        <input type="file" accept=".pdf,.docx,.txt,.md" @change="handleFileChange" />
        <div v-if="fileName" class="file-tip">{{ fileName }}</div>
      </el-form-item>
      <el-form-item label="文档说明"><el-input v-model="form.description" type="textarea" :rows="3" placeholder="描述文档用途、业务范围或适用人群" /></el-form-item>
      <el-form-item label="文档正文">
        <el-input v-model="form.content" type="textarea" :rows="6" placeholder="可直接粘贴正文作为轻量上传方式；如果已选择文件，可留空。" />
      </el-form-item>
      <div v-if="uploading" class="progress"><div class="bar" :style="{ width: `${progress}%` }"></div></div>
    </el-form>
    <template #footer>
      <el-button @click="visible = false">取消</el-button>
      <el-button type="primary" :loading="uploading" @click="handleSubmit">开始上传</el-button>
    </template>
  </el-dialog>
</template>

<script setup>
import { reactive, ref, watch } from 'vue'

const props = defineProps({ modelValue: Boolean, categories: { type: Array, default: () => [] } })
const emit = defineEmits(['update:modelValue', 'submit'])
const visible = ref(false)
const uploading = ref(false)
const progress = ref(0)
const fileName = ref('')
const form = reactive({ name: '', category: '', type: 'MD', description: '', content: '', file: null })

watch(() => props.modelValue, (value) => { visible.value = value }, { immediate: true })
watch(visible, (value) => emit('update:modelValue', value))

function handleFileChange(event) {
  const file = event.target.files?.[0]
  form.file = file || null
  fileName.value = file?.name || ''
  if (file && !form.name) form.name = file.name
}

async function handleSubmit() {
  uploading.value = true
  progress.value = 12
  const timer = setInterval(() => { progress.value = Math.min(progress.value + 18, 92) }, 180)
  try {
    await emit('submit', { ...form })
    progress.value = 100
    visible.value = false
    Object.assign(form, { name: '', category: '', type: 'MD', description: '', content: '', file: null })
    fileName.value = ''
  } finally {
    clearInterval(timer)
    setTimeout(() => {
      uploading.value = false
      progress.value = 0
    }, 300)
  }
}
</script>

<style scoped>
.file-tip { margin-top: 8px; color: var(--text-secondary); font-size: 12px; }
.progress { height: 10px; overflow: hidden; border-radius: 999px; background: var(--bg-soft); }
.bar { height: 100%; background: linear-gradient(90deg, #2f6bff, #20b26b); }
</style>
