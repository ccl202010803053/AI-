<template>
  <div class="message-row" :class="message.role">
    <div v-if="message.role === 'assistant'" class="avatar ai">AI</div>
    <div class="panel-card bubble" :class="{ streaming: isStreaming }">
      <div class="message-meta">
        <strong>{{ message.role === 'assistant' ? 'Nova AI' : '用户' }}</strong>
        <span>{{ timeText }}</span>
      </div>

      <div v-if="message.role === 'assistant'" class="assistant-body">
        <div v-if="isStreaming && !message.content" class="stream-skeleton">
          <div class="skeleton-line wide"></div>
          <div class="skeleton-line"></div>
          <div class="skeleton-line short"></div>
        </div>

        <pre
          v-if="isStreaming || markdownPending"
          class="stream-plain"
          :class="{ delayed: markdownPending }"
        >{{ message.content }}</pre>

        <div
          v-if="!isStreaming && !markdownPending"
          class="markdown-body prose-body"
          v-html="renderedHtml"
          @click="handleCodeAction"
        ></div>

        <div v-if="markdownPending" class="render-tip">长回复正在优化渲染…</div>
      </div>

      <div v-else class="plain-text">{{ message.content }}</div>

      <div v-if="message.role === 'assistant'" class="message-actions">
        <el-button link @click="copyReply">复制</el-button>
        <el-button link @click="$emit('regenerate', message.id)">重新生成</el-button>
        <el-button
          link
          :type="message.feedback === 'like' ? 'primary' : ''"
          @click="$emit('feedback', message.id, 'like')"
        >
          点赞
        </el-button>
        <el-button
          link
          :type="message.feedback === 'dislike' ? 'danger' : ''"
          @click="$emit('feedback', message.id, 'dislike')"
        >
          点踩
        </el-button>
        <el-button link @click="$emit('select-sources', message.id)">查看来源</el-button>
      </div>

      <div v-if="message.role === 'assistant' && message.sources?.length" class="sources-box">
        <div class="sources-head" @click="expanded = !expanded">
          <span>引用来源 {{ message.sources.length }}</span>
          <span>最高 Score {{ highestScore }}</span>
        </div>
        <div v-if="expanded" class="source-list">
          <div
            v-for="item in message.sources"
            :key="item.sourceId"
            class="source-card"
            @click="$emit('show-source', item)"
          >
            <div class="source-title">{{ item.title }}</div>
            <p>{{ item.snippet }}</p>
            <div class="matched-row">
              <span v-for="keyword in item.matchedKeywords" :key="keyword">{{ keyword }}</span>
            </div>
            <div class="source-meta">
              <span>{{ item.category }}</span>
              <span>Score {{ item.score }}</span>
            </div>
            <div class="score-detail">{{ item.scoreDetail }}</div>
          </div>
        </div>
      </div>
    </div>
    <div v-if="message.role === 'user'" class="avatar user">U</div>
  </div>
</template>

<script setup>
import { computed, onBeforeUnmount, ref, watch } from "vue"
import dayjs from "dayjs"
import { ElMessage } from "element-plus"
import { renderMarkdown } from "@/utils/markdown"
import { scheduleIdleTask } from "@/utils/performance"

const LONG_MARKDOWN_THRESHOLD = 1800

const props = defineProps({
  message: { type: Object, required: true },
})
defineEmits(["feedback", "regenerate", "show-source", "select-sources"])

const expanded = ref(Boolean(props.message.sources?.length))
const renderedHtml = ref("")
const markdownPending = ref(false)
let cancelMarkdownTask = null

const timeText = computed(() => dayjs(props.message.createdAt).format("HH:mm"))
const highestScore = computed(() =>
  Math.max(
    ...(props.message.sources || []).map((item) => Number(item.score) || 0),
    0,
  ).toFixed(2),
)
const isStreaming = computed(() =>
  ["sending", "pending", "streaming"].includes(props.message.status),
)

function stopMarkdownTask() {
  cancelMarkdownTask?.()
  cancelMarkdownTask = null
}

function updateRenderedHtml(content) {
  stopMarkdownTask()

  if (props.message.role !== "assistant" || isStreaming.value) {
    markdownPending.value = false
    renderedHtml.value = ""
    return
  }

  if (!content) {
    markdownPending.value = false
    renderedHtml.value = ""
    return
  }

  const renderTask = () => {
    renderedHtml.value = renderMarkdown(content)
    markdownPending.value = false
    cancelMarkdownTask = null
  }

  if (content.length >= LONG_MARKDOWN_THRESHOLD) {
    markdownPending.value = true
    cancelMarkdownTask = scheduleIdleTask(renderTask, 160)
    return
  }

  markdownPending.value = false
  renderTask()
}

watch(
  () => [props.message.content, props.message.status, props.message.role],
  ([content]) => {
    updateRenderedHtml(content || "")
  },
  { immediate: true },
)

watch(
  () => props.message.sources?.length || 0,
  (count) => {
    if (count > 0) expanded.value = true
  },
  { immediate: true },
)

onBeforeUnmount(() => {
  stopMarkdownTask()
})

function copyReply() {
  navigator.clipboard.writeText(props.message.content || "")
  ElMessage.success("回复内容已复制")
}

function handleCodeAction(event) {
  const button = event.target.closest(".code-copy-btn")
  if (!button) return
  navigator.clipboard.writeText(decodeURIComponent(button.dataset.code || ""))
  ElMessage.success("代码已复制")
}
</script>

<style scoped>
.message-row { display: flex; align-items: flex-start; gap: 12px; }
.message-row.user { justify-content: flex-end; }
.avatar { width: 38px; height: 38px; display: grid; place-items: center; border-radius: 14px; font-size: 13px; font-weight: 800; letter-spacing: 0.04em; }
.avatar.ai { color: white; background: linear-gradient(135deg, #2f6bff, #20b26b); }
.avatar.user { color: var(--primary); background: var(--primary-soft); }
.bubble { max-width: min(840px, calc(100% - 100px)); padding: 20px; box-shadow: none; }
.bubble.streaming { border-color: rgba(47, 107, 255, 0.22); box-shadow: 0 0 0 1px rgba(47, 107, 255, 0.08); }
.message-meta { display: flex; align-items: center; gap: 10px; margin-bottom: 14px; }
.message-meta strong { font-size: 15px; font-weight: 700; }
.message-meta span { color: var(--text-tertiary); font-size: 12px; }
.assistant-body { display: flex; flex-direction: column; gap: 14px; }
.plain-text { white-space: pre-wrap; line-height: 1.9; font-size: 15px; font-weight: 500; }
.prose-body { font-size: 15px; font-weight: 500; color: var(--text-primary); }
.stream-plain {
  margin: 0;
  white-space: pre-wrap;
  word-break: break-word;
  font-family: inherit;
  font-size: 15px;
  line-height: 1.9;
  font-weight: 500;
  color: var(--text-primary);
}
.stream-plain.delayed {
  opacity: 0.92;
}
.render-tip {
  font-size: 12px;
  color: var(--text-tertiary);
}
.stream-skeleton { display: flex; flex-direction: column; gap: 10px; margin-bottom: 4px; }
.skeleton-line {
  height: 12px;
  border-radius: 999px;
  background: linear-gradient(90deg, rgba(47, 107, 255, 0.08), rgba(47, 107, 255, 0.2), rgba(47, 107, 255, 0.08));
  background-size: 200% 100%;
  animation: skeleton-flow 1.4s linear infinite;
}
.skeleton-line.wide { width: 88%; }
.skeleton-line { width: 72%; }
.skeleton-line.short { width: 56%; }
.message-actions { display: flex; flex-wrap: wrap; gap: 8px; margin-top: 14px; }
.sources-box { margin-top: 14px; border-radius: 18px; background: var(--bg-input); }
.sources-head { display: flex; justify-content: space-between; padding: 14px 16px; cursor: pointer; color: var(--text-secondary); }
.source-list { padding: 0 14px 14px; }
.source-card { padding: 14px; border-radius: 16px; background: var(--bg-panel); border: 1px solid var(--border-color); cursor: pointer; }
.source-card + .source-card { margin-top: 10px; }
.source-title { font-weight: 700; }
.source-card p { margin: 10px 0; color: var(--text-secondary); line-height: 1.7; }
.matched-row { display: flex; flex-wrap: wrap; gap: 8px; margin-bottom: 10px; }
.matched-row span { padding: 4px 8px; border-radius: 999px; background: var(--primary-soft); color: var(--primary); font-size: 12px; }
.source-meta { display: flex; justify-content: space-between; color: var(--text-tertiary); font-size: 12px; }
.score-detail { margin-top: 8px; color: var(--text-tertiary); font-size: 12px; }

@keyframes skeleton-flow {
  0% { background-position: 200% 0; }
  100% { background-position: -200% 0; }
}
</style>
