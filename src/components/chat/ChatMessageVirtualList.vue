<template>
  <div ref="containerRef" class="message-scroll" @scroll="handleScroll">
    <div class="virtual-spacer" :style="{ height: `${totalHeight}px` }">
      <div
        v-for="entry in visibleItems"
        :key="entry.message.id"
        class="virtual-item"
        :style="{ transform: `translateY(${entry.top}px)` }"
        :ref="(el) => setItemRef(el, entry.message.id)"
      >
        <ChatMessage
          :message="entry.message"
          @feedback="(messageId, feedback) => $emit('feedback', messageId, feedback)"
          @regenerate="(messageId) => $emit('regenerate', messageId)"
          @show-source="(source) => $emit('show-source', source)"
          @select-sources="(messageId) => $emit('select-sources', messageId)"
        />
      </div>
    </div>
  </div>
</template>

<script setup>
import {
  computed,
  nextTick,
  onBeforeUnmount,
  onMounted,
  ref,
  watch,
} from "vue"
import ChatMessage from "@/components/chat/ChatMessage.vue"
import { rafThrottle } from "@/utils/performance"

const DEFAULT_ITEM_HEIGHT = 196
const OVERSCAN = 5
const BOTTOM_THRESHOLD = 120

const props = defineProps({
  messages: {
    type: Array,
    default: () => [],
  },
})

const emit = defineEmits([
  "feedback",
  "regenerate",
  "show-source",
  "select-sources",
  "near-bottom-change",
])

const containerRef = ref(null)
const viewportHeight = ref(0)
const scrollTop = ref(0)
const nearBottom = ref(true)
const measuredHeights = ref({})
const itemElements = new Map()
const itemObservers = new Map()
let containerObserver = null

function getItemHeight(messageId) {
  return measuredHeights.value[messageId] || DEFAULT_ITEM_HEIGHT
}

const offsets = computed(() => {
  let cursor = 0
  return props.messages.map((message) => {
    const top = cursor
    cursor += getItemHeight(message.id) + 16
    return { id: message.id, top }
  })
})

const totalHeight = computed(() => {
  if (!props.messages.length) return 0
  const last = props.messages.at(-1)
  const offset = offsets.value.at(-1)?.top || 0
  return offset + getItemHeight(last.id)
})

const visibleRange = computed(() => {
  const startTop = Math.max(0, scrollTop.value - OVERSCAN * DEFAULT_ITEM_HEIGHT)
  const endTop =
    scrollTop.value + viewportHeight.value + OVERSCAN * DEFAULT_ITEM_HEIGHT

  let start = 0
  while (
    start < props.messages.length &&
    offsets.value[start].top + getItemHeight(props.messages[start].id) < startTop
  ) {
    start += 1
  }

  let end = start
  while (end < props.messages.length && offsets.value[end].top < endTop) {
    end += 1
  }

  return { start, end }
})

const visibleItems = computed(() =>
  props.messages.slice(visibleRange.value.start, visibleRange.value.end).map((message, index) => {
    const actualIndex = visibleRange.value.start + index
    return {
      message,
      top: offsets.value[actualIndex]?.top || 0,
    }
  }),
)

function updateNearBottom() {
  const el = containerRef.value
  if (!el) return

  const nextNearBottom =
    el.scrollHeight - el.scrollTop - el.clientHeight <= BOTTOM_THRESHOLD

  if (nextNearBottom === nearBottom.value) return

  nearBottom.value = nextNearBottom
  emit("near-bottom-change", nextNearBottom)
}

function updateViewport() {
  viewportHeight.value = containerRef.value?.clientHeight || 0
  updateNearBottom()
}

const handleScroll = rafThrottle(() => {
  scrollTop.value = containerRef.value?.scrollTop || 0
  updateNearBottom()
})

function setMeasuredHeight(messageId, height) {
  const current = measuredHeights.value[messageId]
  if (current === height || !height) return
  measuredHeights.value = { ...measuredHeights.value, [messageId]: height }
}

function teardownItemObserver(messageId) {
  itemObservers.get(messageId)?.disconnect()
  itemObservers.delete(messageId)
  itemElements.delete(messageId)
}

function setItemRef(el, messageId) {
  if (!el) {
    teardownItemObserver(messageId)
    return
  }

  itemElements.set(messageId, el)

  if (itemObservers.has(messageId)) return

  const observer = new ResizeObserver((entries) => {
    const entry = entries[0]
    setMeasuredHeight(messageId, Math.ceil(entry.contentRect.height))
  })

  observer.observe(el)
  itemObservers.set(messageId, observer)
  setMeasuredHeight(messageId, Math.ceil(el.getBoundingClientRect().height))
}

function resetMeasurements() {
  measuredHeights.value = {}
  scrollTop.value = containerRef.value?.scrollTop || 0
  nextTick(updateViewport)
}

function scrollToBottom(behavior = "auto") {
  const el = containerRef.value
  if (!el) return

  el.scrollTo({
    top: Math.max(el.scrollHeight, totalHeight.value),
    behavior,
  })
}

function isNearBottom() {
  return nearBottom.value
}

defineExpose({
  scrollToBottom,
  isNearBottom,
})

watch(
  () => props.messages,
  () => {
    resetMeasurements()
  },
)

watch(
  () => props.messages.length,
  () => {
    nextTick(updateViewport)
  },
)

onMounted(() => {
  containerObserver = new ResizeObserver(updateViewport)
  if (containerRef.value) {
    containerObserver.observe(containerRef.value)
  }
  nextTick(updateViewport)
  emit("near-bottom-change", nearBottom.value)
})

onBeforeUnmount(() => {
  handleScroll.cancel?.()
  containerObserver?.disconnect()
  itemObservers.forEach((observer) => observer.disconnect())
  itemObservers.clear()
  itemElements.clear()
})
</script>

<style scoped>
.message-scroll {
  flex: 1;
  min-height: 580px;
  max-height: calc(100vh - 290px);
  overflow: auto;
  margin: 18px 0;
  padding-right: 6px;
}

.virtual-spacer {
  position: relative;
  min-height: 100%;
}

.virtual-item {
  position: absolute;
  top: 0;
  left: 0;
  right: 0;
}
</style>
