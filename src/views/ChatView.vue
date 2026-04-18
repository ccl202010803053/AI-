<template>
  <div class="chat-page">
    <ConversationSidebar
      :collapsed="leftCollapsed"
      :loading="chatStore.loading"
      :groups="conversationGroups"
      :active-id="chatStore.activeConversationId"
      :keyword="chatStore.searchKeyword"
      @toggle="leftCollapsed = !leftCollapsed"
      @create="handleCreate"
      @search="chatStore.updateSearchKeyword"
      @select="handleSelect"
      @rename="handleRename"
      @pin="chatStore.togglePin"
      @delete="handleDelete"
      @favorite="chatStore.toggleFavorite"
    />

    <div class="panel-card chat-main">
      <div class="chat-toolbar">
        <div>
          <h2>{{ chatStore.activeConversation?.title || "新的对话" }}</h2>
          <p class="text-secondary">{{ selectedModel }} · 后端 SSE 流式生成</p>
        </div>
        <div class="toolbar-actions">
          <el-button @click="chatStore.exportActiveConversation()">导出 Markdown</el-button>
          <el-button type="primary" plain @click="showShortcuts = true">快捷提示</el-button>
        </div>
      </div>

      <ChatMessageVirtualList
        v-if="activeMessages.length"
        ref="messageListRef"
        :messages="activeMessages"
        @feedback="chatStore.setFeedback"
        @regenerate="chatStore.regenerateReply"
        @show-source="openSourceDetail"
        @select-sources="chatStore.setActiveSourceMessage"
        @near-bottom-change="handleNearBottomChange"
      />

      <div v-else class="welcome-state">
        <div class="hero">
          <span class="pill">AI Workspace</span>
          <h1>把对话、知识库与来源检索放进同一个工作台</h1>
          <p>现在聊天、知识库、Dashboard 和个人中心都走真实后端接口，来源侧栏展示的也是后端检索返回的真实 chunks。</p>
        </div>
        <div class="recommend-grid">
          <div
            v-for="item in chatStore.recommendedQuestions"
            :key="item"
            class="recommend-card"
            @click="quickAsk(item)"
          >
            {{ item }}
          </div>
        </div>
      </div>

      <div v-if="activeMessages.length" class="follow-up">
        <div v-for="item in followUps" :key="item" class="tag-chip" @click="quickAsk(item)">
          {{ item }}
        </div>
      </div>

      <ChatComposer
        v-model="selectedModel"
        :models="chatStore.models"
        :generating="chatStore.generating"
        :prompt-templates="chatStore.promptTemplates"
        :autofocus-key="focusKey"
        @submit="handleSubmit"
        @stop="chatStore.stopGenerating"
        @apply-template="quickAsk"
      />
    </div>

    <SourceSidebar
      :collapsed="rightCollapsed"
      :sources="chatStore.activeSources"
      @toggle="rightCollapsed = !rightCollapsed"
      @show-source="openSourceDetail"
    />

    <el-dialog v-model="sourceVisible" width="720px" title="来源详情">
      <template v-if="sourceDetail">
        <div class="panel-card source-detail">
          <div class="detail-head">
            <strong>{{ sourceDetail.title }}</strong>
            <el-tag>{{ sourceDetail.category }}</el-tag>
          </div>
          <p>{{ sourceDetail.snippet }}</p>
          <div class="detail-matches">
            <span v-for="keyword in sourceDetail.matchedKeywords" :key="keyword">{{ keyword }}</span>
          </div>
          <div class="detail-meta">
            <span>类型 {{ sourceDetail.type }}</span>
            <span>页码 {{ sourceDetail.page }}</span>
            <span>得分 {{ sourceDetail.score }}</span>
          </div>
          <div class="detail-score">{{ sourceDetail.scoreDetail }}</div>
        </div>
      </template>
    </el-dialog>

    <el-dialog v-model="showShortcuts" width="460px" title="快捷提示">
      <div class="shortcut-list">
        <div class="shortcut-item"><strong>Enter</strong><span>发送消息</span></div>
        <div class="shortcut-item"><strong>Shift + Enter</strong><span>换行输入</span></div>
        <div class="shortcut-item"><strong>点击来源卡片</strong><span>查看命中详情</span></div>
      </div>
    </el-dialog>
  </div>
</template>

<script setup>
import { computed, nextTick, onMounted, ref, watch } from "vue"
import { ElMessage, ElMessageBox } from "element-plus"
import { useChatStore } from "@/stores/chat"
import ChatComposer from "@/components/chat/ChatComposer.vue"
import ChatMessageVirtualList from "@/components/chat/ChatMessageVirtualList.vue"
import ConversationSidebar from "@/components/chat/ConversationSidebar.vue"
import SourceSidebar from "@/components/chat/SourceSidebar.vue"
import { rafThrottle } from "@/utils/performance"

const chatStore = useChatStore()
const leftCollapsed = ref(false)
const rightCollapsed = ref(false)
const selectedModel = ref("qwen2.5:7b-instruct")
const sourceVisible = ref(false)
const sourceDetail = ref(null)
const showShortcuts = ref(false)
const focusKey = ref(0)
const messageListRef = ref(null)
const shouldFollowBottom = ref(true)
const followUps = ["继续追问这个主题", "改写成汇报版本", "整理成操作清单"]

const conversationGroups = computed(() =>
  [
    { key: "today", label: "今天", items: chatStore.groupedConversations.today },
    { key: "recent", label: "最近 7 天", items: chatStore.groupedConversations.recent },
    { key: "earlier", label: "更早", items: chatStore.groupedConversations.earlier },
  ].filter((group) => group.items.length),
)

const activeMessages = computed(
  () => chatStore.activeConversation?.messages || [],
)

const lastMessage = computed(() => activeMessages.value.at(-1) || null)

const syncScrollToBottom = rafThrottle((behavior = "auto") => {
  messageListRef.value?.scrollToBottom(behavior)
})

function resolveModel(preferred) {
  if (preferred && chatStore.models.includes(preferred)) return preferred
  return chatStore.models[0] || "qwen2.5:7b-instruct"
}

async function handleCreate() {
  await chatStore.createConversation()
  focusKey.value += 1
}

async function handleSelect(id) {
  await chatStore.setActiveConversation(id)
}

async function handleRename(item) {
  try {
    const result = await ElMessageBox.prompt("请输入新的会话标题", "重命名会话", {
      inputValue: item.title,
    })
    await chatStore.renameConversation(item.id, result.value)
  } catch (error) {
    return
  }
}

async function handleDelete(id) {
  try {
    await ElMessageBox.confirm("删除后不可恢复，是否继续？", "删除确认", {
      type: "warning",
    })
    await chatStore.deleteConversation(id)
    ElMessage.success("会话已删除")
  } catch (error) {
    return
  }
}

async function handleSubmit(payload) {
  shouldFollowBottom.value = true
  await chatStore.sendMessage(payload)
}

function openSourceDetail(source) {
  sourceDetail.value = source
  sourceVisible.value = true
}

function quickAsk(text) {
  handleSubmit({ text, model: selectedModel.value })
}

function handleNearBottomChange(value) {
  shouldFollowBottom.value = value
}

function keepScrollAtBottom(behavior = "auto") {
  nextTick(() => {
    if (!shouldFollowBottom.value && !chatStore.generating) return
    syncScrollToBottom(behavior)
  })
}

onMounted(async () => {
  await chatStore.bootstrap()
  selectedModel.value = resolveModel(chatStore.activeConversation?.model)
  keepScrollAtBottom("auto")
})

watch(
  () => chatStore.activeConversationId,
  () => {
    selectedModel.value = resolveModel(chatStore.activeConversation?.model)
    shouldFollowBottom.value = true
    keepScrollAtBottom("auto")
  },
)

watch(
  () => activeMessages.value.length,
  (length, previousLength) => {
    if (!length) return
    const behavior = previousLength ? "smooth" : "auto"
    if (shouldFollowBottom.value || chatStore.generating) {
      keepScrollAtBottom(behavior)
    }
  },
)

watch(
  () => [lastMessage.value?.id, lastMessage.value?.content?.length, lastMessage.value?.status],
  ([, , status]) => {
    if (!chatStore.generating && status !== "streaming") return
    if (shouldFollowBottom.value) {
      keepScrollAtBottom("auto")
    }
  },
)
</script>

<style scoped>
.chat-page { display: flex; gap: 18px; align-items: stretch; }
.chat-main { flex: 1; min-width: 0; padding: 20px; display: flex; flex-direction: column; box-shadow: none; }
.chat-toolbar { display: flex; justify-content: space-between; gap: 16px; }
.chat-toolbar h2, .chat-toolbar p { margin: 0; }
.chat-toolbar p { margin-top: 6px; }
.toolbar-actions { display: flex; gap: 10px; }
.welcome-state { display: flex; flex-direction: column; gap: 22px; justify-content: center; min-height: 520px; margin: 18px 0; }
.hero { padding: 34px; border-radius: 30px; background: radial-gradient(circle at top right, rgba(47, 107, 255, 0.2), transparent 30%), linear-gradient(135deg, var(--bg-input), transparent); }
.pill { display: inline-block; padding: 8px 12px; border-radius: 999px; background: var(--primary-soft); color: var(--primary); }
.hero h1 { margin: 16px 0 10px; max-width: 760px; font-size: 42px; line-height: 1.18; }
.hero p { max-width: 720px; margin: 0; color: var(--text-secondary); line-height: 1.75; }
.recommend-grid { display: grid; grid-template-columns: repeat(2, minmax(0, 1fr)); gap: 14px; }
.recommend-card { padding: 18px; border-radius: 20px; border: 1px solid var(--border-color); background: var(--bg-panel); cursor: pointer; }
.follow-up { display: flex; flex-wrap: wrap; gap: 10px; margin-bottom: 12px; }
.source-detail { padding: 20px; }
.detail-head, .detail-meta { display: flex; justify-content: space-between; gap: 12px; }
.source-detail p { margin: 14px 0; color: var(--text-secondary); line-height: 1.8; }
.detail-matches { display: flex; flex-wrap: wrap; gap: 8px; margin-bottom: 14px; }
.detail-matches span { padding: 5px 10px; border-radius: 999px; font-size: 12px; color: var(--primary); background: var(--primary-soft); }
.detail-meta, .detail-score { color: var(--text-tertiary); font-size: 12px; }
.detail-score { margin-top: 10px; }
.shortcut-list { display: flex; flex-direction: column; gap: 12px; }
.shortcut-item { display: flex; justify-content: space-between; padding: 14px 16px; border-radius: 16px; background: var(--bg-input); }
</style>
