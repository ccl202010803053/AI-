import { defineStore } from "pinia"
import dayjs from "dayjs"
import { ElMessage } from "element-plus"
import {
  createConversationApi,
  deleteConversationApi,
  feedbackMessageApi,
  generateAssistantReplyApi,
  getConversationMessagesApi,
  getConversationsApi,
  getModelsApi,
  getPromptTemplatesApi,
  getRecommendedQuestionsApi,
  regenerateMessageApi,
  stopConversationGenerationApi,
  updateConversationApi,
} from "@/api/chat"
import { downloadText, groupByDateLabel } from "@/utils/helpers"

const STREAM_FLUSH_INTERVAL = 80
const STREAM_FORCE_FLUSH_SIZE = 120

function pickAvailableModel(preferred, models = []) {
  if (preferred && models.includes(preferred)) return preferred
  return models[0] || "qwen2.5:7b-instruct"
}

export const useChatStore = defineStore("chat", {
  state: () => ({
    conversations: [],
    activeConversationId: "",
    loading: false,
    generating: false,
    streamController: null,
    abortController: null,
    activeSourceMessageId: "",
    searchKeyword: "",
    recommendedQuestions: [],
    promptTemplates: [],
    models: [],
  }),
  getters: {
    activeConversation(state) {
      return (
        state.conversations.find(
          (item) => String(item.id) === String(state.activeConversationId),
        ) || null
      )
    },
    groupedConversations(state) {
      return groupByDateLabel(
        state.conversations.filter((item) =>
          item.title.toLowerCase().includes(state.searchKeyword.toLowerCase()),
        ),
      )
    },
    activeSources(state) {
      const conversation = state.conversations.find(
        (item) => String(item.id) === String(state.activeConversationId),
      )
      const target = conversation?.messages?.find(
        (item) => String(item.id) === String(state.activeSourceMessageId),
      )
      return target?.sources || []
    },
  },
  actions: {
    async bootstrap() {
      this.loading = true
      try {
        const [conversations, questions, templates, models] = await Promise.all([
          getConversationsApi(),
          getRecommendedQuestionsApi(),
          getPromptTemplatesApi(),
          getModelsApi(),
        ])

        this.models = [...new Set(models)].filter(Boolean)
        this.recommendedQuestions = questions
        this.promptTemplates = templates
        this.conversations = conversations.map((item) => ({
          ...item,
          model: pickAvailableModel(item.model, this.models),
          messages: item.messages || [],
        }))

        if (!this.activeConversationId && this.conversations[0]) {
          await this.setActiveConversation(this.conversations[0].id)
        }
      } finally {
        this.loading = false
      }
    },

    async refreshConversationList() {
      const conversations = await getConversationsApi()
      this.conversations = conversations.map((item) => {
        const existing = this.conversations.find(
          (conv) => String(conv.id) === String(item.id),
        )
        return {
          ...item,
          model: pickAvailableModel(item.model, this.models),
          messages: existing?.messages || [],
        }
      })
    },

    async ensureConversationMessages(id) {
      const conversation = this.conversations.find(
        (item) => String(item.id) === String(id),
      )
      if (!conversation) return

      const detail = await getConversationMessagesApi(id)
      conversation.messages = detail.messages || []

      const latestAssistant =
        [...conversation.messages]
          .reverse()
          .find((item) => item.role === "assistant" && item.sources?.length) ||
        conversation.messages.filter((item) => item.role === "assistant").at(-1)

      this.activeSourceMessageId = latestAssistant?.id || ""
    },

    async setActiveConversation(id) {
      this.activeConversationId = id
      await this.ensureConversationMessages(id)
    },

    updateSearchKeyword(keyword) {
      this.searchKeyword = keyword || ""
    },

    async createConversation() {
      const created = await createConversationApi({
        model: pickAvailableModel(this.models[0], this.models),
      })

      const conversation = { ...created, messages: [] }
      this.conversations.unshift(conversation)
      this.activeConversationId = conversation.id
      this.activeSourceMessageId = ""
      return conversation
    },

    async updateConversation(conversation, payload = {}) {
      const updated = await updateConversationApi(conversation.id, payload)
      const target = this.conversations.find(
        (item) => String(item.id) === String(conversation.id),
      )
      if (target) Object.assign(target, updated)
      await this.refreshConversationList()
    },

    async renameConversation(id, title) {
      const conversation = this.conversations.find(
        (item) => String(item.id) === String(id),
      )
      if (!conversation) return
      await this.updateConversation(conversation, { title })
    },

    async togglePin(id) {
      const conversation = this.conversations.find(
        (item) => String(item.id) === String(id),
      )
      if (!conversation) return
      await this.updateConversation(conversation, { pinned: !conversation.pinned })
    },

    async toggleFavorite(id) {
      const conversation = this.conversations.find(
        (item) => String(item.id) === String(id),
      )
      if (!conversation) return
      await this.updateConversation(conversation, {
        favorite: !conversation.favorite,
      })
    },

    async deleteConversation(id) {
      await deleteConversationApi(id)
      this.conversations = this.conversations.filter(
        (item) => String(item.id) !== String(id),
      )

      const nextId = this.conversations[0]?.id || ""
      this.activeConversationId = nextId
      if (nextId) {
        await this.ensureConversationMessages(nextId)
      }
    },

    setActiveSourceMessage(id) {
      this.activeSourceMessageId = id
    },

    async stopGenerating() {
      if (this.streamController) this.streamController.stopped = true

      const conversationId = this.activeConversationId
      if (conversationId) {
        stopConversationGenerationApi(conversationId).catch(() => {})
      }

      if (this.abortController) {
        this.abortController.abort()
      }

      this.generating = false
    },

    async sendMessage({ text, model }) {
      let conversation = this.activeConversation
      if (!conversation) {
        conversation = await this.createConversation()
      }

      const targetConversation =
        this.conversations.find(
          (item) => String(item.id) === String(conversation.id),
        ) || conversation

      targetConversation.model = pickAvailableModel(
        model || targetConversation.model,
        this.models,
      )
      targetConversation.messages = targetConversation.messages || []
      targetConversation.messages.push({
        id: `local_user_${Date.now()}`,
        role: "user",
        content: text,
        createdAt: new Date().toISOString(),
        status: "success",
        feedback: null,
        sources: [],
        tokens: 80,
      })
      targetConversation.messageCount = (targetConversation.messageCount || 0) + 1

      await this.generateReply(targetConversation, text)
    },

    async regenerateReply(messageId) {
      const message = await regenerateMessageApi(messageId)
      const conversation = this.activeConversation
      if (!conversation) return

      const index = conversation.messages.findIndex(
        (item) => String(item.id) === String(messageId),
      )
      if (index > -1) {
        conversation.messages.splice(index, 1, message)
      }
      this.activeSourceMessageId = message.id

      await this.refreshConversationList()
      await this.ensureConversationMessages(conversation.id)
    },

    async generateReply(conversation, prompt) {
      this.generating = true

      const targetConversation =
        this.conversations.find(
          (item) => String(item.id) === String(conversation.id),
        ) || conversation

      const placeholder = {
        id: `local_assistant_${Date.now()}`,
        role: "assistant",
        content: "",
        createdAt: new Date().toISOString(),
        status: "pending",
        feedback: null,
        sources: [],
        tokens: 0,
        model: targetConversation.model,
      }

      targetConversation.messages.push(placeholder)
      const streamingIndex = targetConversation.messages.length - 1

      const getStreamingMessage = () => targetConversation.messages[streamingIndex]

      const patchStreamingMessage = (patch) => {
        const current = getStreamingMessage()
        if (!current) return null
        Object.assign(current, patch)
        return current
      }

      try {
        const controller = { stopped: false }
        const abortController = new AbortController()
        let bufferedText = ""
        let flushTimer = null
        let finalMessage = null
        let streamResolved = false
        let resolveStreamSettled = () => {}
        const streamSettled = new Promise((resolve) => {
          resolveStreamSettled = resolve
        })

        this.streamController = controller
        this.abortController = abortController

        const settleStream = () => {
          if (streamResolved) return
          streamResolved = true

          if (flushTimer) {
            clearTimeout(flushTimer)
            flushTimer = null
          }

          resolveStreamSettled()
        }

        const flushBufferedText = () => {
          flushTimer = null

          const current = getStreamingMessage()
          if (!current) {
            settleStream()
            return
          }

          if (bufferedText) {
            patchStreamingMessage({
              content: `${current.content || ""}${bufferedText}`,
              status: "streaming",
            })
            bufferedText = ""
          }

          if (finalMessage) {
            const latest = getStreamingMessage()
            patchStreamingMessage({
              ...finalMessage,
              content: latest?.content || finalMessage.content,
              status: finalMessage.status || "success",
              sources: [...(finalMessage.sources || [])],
            })
            this.activeSourceMessageId = finalMessage.id || latest?.id || ""
            finalMessage = null
            settleStream()
          }
        }

        const scheduleFlush = (force = false) => {
          if (force) {
            if (flushTimer) {
              clearTimeout(flushTimer)
              flushTimer = null
            }
            flushBufferedText()
            return
          }

          if (flushTimer) return
          flushTimer = window.setTimeout(flushBufferedText, STREAM_FLUSH_INTERVAL)
        }

        await generateAssistantReplyApi({
          conversationId: targetConversation.id,
          prompt,
          model: targetConversation.model,
          signal: abortController.signal,
          onChunk: (chunk) => {
            if (controller.stopped || !chunk) return

            bufferedText += chunk
            scheduleFlush(bufferedText.length >= STREAM_FORCE_FLUSH_SIZE)
          },
          onDone: (message) => {
            const current = getStreamingMessage()
            finalMessage = message

            if (!bufferedText && !(current?.content || "") && message.content) {
              bufferedText = message.content
            }

            scheduleFlush(Boolean(finalMessage && bufferedText.length >= STREAM_FORCE_FLUSH_SIZE))
            if (!bufferedText) {
              flushBufferedText()
            }
          },
          onStopped: () => {
            controller.stopped = true
            scheduleFlush(true)
            patchStreamingMessage({
              status: "stopped",
              content: getStreamingMessage()?.content || "已停止生成",
            })
            settleStream()
          },
        })

        this.generating = false

        if (bufferedText || finalMessage) {
          scheduleFlush(true)
        } else {
          settleStream()
        }

        await streamSettled
        await this.refreshConversationList()
        await this.ensureConversationMessages(targetConversation.id)
      } catch (error) {
        const stopped = error?.name === "AbortError" || this.streamController?.stopped
        const current = getStreamingMessage()
        patchStreamingMessage({
          status: stopped ? "stopped" : "failed",
          content:
            stopped && !(current?.content || "").trim()
              ? "已停止生成"
              : current?.content || "",
        })

        if (stopped) {
          ElMessage.info("已停止生成")
        } else if (!/network error/i.test(error.message || "")) {
          ElMessage.error(
            error.message || "生成失败，请确认后端和模型服务正在运行",
          )
        }
      } finally {
        this.generating = false
        this.streamController = null
        this.abortController = null
      }
    },

    async setFeedback(messageId, feedback) {
      const message = this.activeConversation?.messages.find(
        (item) => String(item.id) === String(messageId),
      )
      if (!message) return

      const next = message.feedback === feedback ? null : feedback
      message.feedback = next
      await feedbackMessageApi(messageId, next)
    },

    exportActiveConversation() {
      const conversation = this.activeConversation
      if (!conversation) return

      const content = (conversation.messages || [])
        .map((item) => `## ${item.role === "user" ? "用户" : "AI"}\n\n${item.content}`)
        .join("\n\n")

      downloadText(
        `${conversation.title}-${dayjs().format("YYYYMMDD-HHmm")}.md`,
        content,
      )
      ElMessage.success("会话已导出为 Markdown")
    },
  },
})
