<template>
  <div class="layout-root">
    <aside class="glass-card layout-aside">
      <AppLogo />
      <nav class="nav-list">
        <router-link v-for="item in menus" :key="item.path" :to="item.path" class="nav-item" active-class="active">
          <component :is="item.icon" />
          <span>{{ item.label }}</span>
        </router-link>
      </nav>
      <div class="panel-card tip-card">
        <strong>工作台亮点</strong>
        <p>统一串联 AI 对话、知识库检索、来源展示、系统通知和主题切换，前后端数据链路已经打通。</p>
      </div>
    </aside>

    <div class="layout-main">
      <header class="glass-card layout-header">
        <div>
          <div class="title">{{ appStore.pageTitle }}</div>
          <div class="subtitle">AI 知识库对话平台</div>
        </div>
        <div class="header-actions">
          <div class="search-wrap">
            <el-input
              v-model="search"
              placeholder="搜索会话、文档、公告"
              class="header-search"
              clearable
              @focus="searchFocused = true"
              @blur="handleBlur"
              @keyup.enter="handleSearch"
            >
              <template #prefix>
                <el-icon><Search /></el-icon>
              </template>
            </el-input>
            <div v-if="searchFocused && search.trim()" class="search-panel">
              <div v-if="conversationMatches.length" class="search-section">
                <div class="section-label">会话</div>
                <button v-for="item in conversationMatches" :key="item.id" class="search-item" @mousedown.prevent="openConversation(item.id)">
                  <strong>{{ item.title }}</strong>
                  <span>{{ item.model }}</span>
                </button>
              </div>
              <div v-if="notificationMatches.length" class="search-section">
                <div class="section-label">通知</div>
                <button v-for="item in notificationMatches" :key="item.id" class="search-item" @mousedown.prevent="openNotice(item)">
                  <strong>{{ item.title }}</strong>
                  <span>{{ item.level }}</span>
                </button>
              </div>
              <div class="search-section">
                <div class="section-label">知识库</div>
                <button class="search-item primary" @mousedown.prevent="handleSearch">搜索文档 “{{ search }}”</button>
              </div>
            </div>
          </div>

          <ThemeToggle />

          <el-badge :value="appStore.notifications.length" :max="99">
            <el-button circle class="icon-button" @click="noticeVisible = true" title="系统通知">
              <el-icon :size="18"><Bell /></el-icon>
            </el-button>
          </el-badge>

          <el-dropdown>
            <div class="panel-card user-entry">
              <img :src="authStore.user?.avatar" alt="avatar" />
              <div>
                <strong>{{ authStore.user?.name }}</strong>
                <div>{{ authStore.user?.team }}</div>
              </div>
            </div>
            <template #dropdown>
              <el-dropdown-menu>
                <el-dropdown-item @click="router.push('/profile')">个人中心</el-dropdown-item>
                <el-dropdown-item divided @click="handleLogout">退出登录</el-dropdown-item>
              </el-dropdown-menu>
            </template>
          </el-dropdown>
        </div>
      </header>

      <main class="layout-content">
        <router-view />
      </main>
    </div>

    <el-drawer v-model="noticeVisible" title="系统通知" size="420px">
      <div class="notice-list">
        <div v-for="item in filteredNotifications" :key="item.id" class="panel-card notice-card">
          <div class="notice-icon" :class="item.level">{{ noticeInitial(item.level) }}</div>
          <div class="notice-body">
            <div class="notice-head">
              <strong>{{ item.title }}</strong>
              <el-tag size="small">{{ item.level }}</el-tag>
            </div>
            <p>{{ item.content }}</p>
          </div>
        </div>
      </div>
    </el-drawer>
  </div>
</template>

<script setup>
import { computed, nextTick, onMounted, ref } from 'vue'
import { useRouter } from 'vue-router'
import { Bell, ChatDotRound, DataAnalysis, Files, Search, User } from '@element-plus/icons-vue'
import AppLogo from '@/components/common/AppLogo.vue'
import ThemeToggle from '@/components/common/ThemeToggle.vue'
import { useAppStore } from '@/stores/app'
import { useAuthStore } from '@/stores/auth'
import { useChatStore } from '@/stores/chat'
import { useKbStore } from '@/stores/kb'

const router = useRouter()
const appStore = useAppStore()
const authStore = useAuthStore()
const chatStore = useChatStore()
const kbStore = useKbStore()

const search = ref('')
const searchFocused = ref(false)
const noticeVisible = ref(false)
const noticeKeyword = ref('')

const menus = [
  { path: '/chat', label: '智能对话', icon: ChatDotRound },
  { path: '/knowledge', label: '知识库管理', icon: Files },
  { path: '/dashboard', label: '数据概览', icon: DataAnalysis },
  { path: '/profile', label: '个人中心', icon: User }
]

const conversationMatches = computed(() =>
  chatStore.conversations
    .filter((item) => item.title?.toLowerCase().includes(search.value.trim().toLowerCase()))
    .slice(0, 4)
)

const notificationMatches = computed(() =>
  appStore.notifications
    .filter((item) => `${item.title}${item.content}`.toLowerCase().includes(search.value.trim().toLowerCase()))
    .slice(0, 4)
)

const filteredNotifications = computed(() => {
  if (!noticeKeyword.value.trim()) return appStore.notifications
  return appStore.notifications.filter((item) =>
    `${item.title}${item.content}`.toLowerCase().includes(noticeKeyword.value.trim().toLowerCase())
  )
})

function handleLogout() {
  authStore.logout()
  router.push('/login')
}

function noticeInitial(level) {
  return (level || 'i').slice(0, 1).toUpperCase()
}

async function openConversation(id) {
  searchFocused.value = false
  search.value = ''
  await router.push('/chat')
  await nextTick()
  await chatStore.setActiveConversation(id)
}

function openNotice(item) {
  noticeVisible.value = true
  noticeKeyword.value = item.title
  searchFocused.value = false
}

async function handleSearch() {
  const keyword = search.value.trim()
  if (!keyword) return

  if (conversationMatches.value.length) {
    await openConversation(conversationMatches.value[0].id)
    chatStore.updateSearchKeyword(keyword)
    return
  }

  chatStore.updateSearchKeyword(keyword)
  await router.push('/knowledge')
  await kbStore.fetchDocuments({ keyword, page: 1 })
  searchFocused.value = false
}

function handleBlur() {
  setTimeout(() => {
    searchFocused.value = false
  }, 150)
}

onMounted(async () => {
  await appStore.fetchNotifications()
  if (!chatStore.conversations.length) {
    chatStore.bootstrap().catch(() => {})
  }
})
</script>

<style scoped>
.layout-root { display: grid; grid-template-columns: 260px minmax(0, 1fr); gap: 18px; padding: 18px; }
.layout-aside { position: sticky; top: 18px; height: calc(100vh - 36px); padding: 22px 18px; display: flex; flex-direction: column; }
.nav-list { display: flex; flex-direction: column; gap: 10px; margin: 28px 0; }
.nav-item { display: flex; align-items: center; gap: 12px; padding: 14px 16px; border-radius: 18px; color: var(--text-secondary); }
.nav-item.active, .nav-item:hover { color: var(--primary); background: var(--primary-soft); }
.tip-card { margin-top: auto; padding: 18px; }
.tip-card p { margin: 8px 0 0; color: var(--text-secondary); line-height: 1.7; font-size: 13px; }
.layout-header { display: flex; align-items: center; justify-content: space-between; gap: 18px; padding: 18px 22px; }
.title { font-size: 24px; font-weight: 700; }
.subtitle { margin-top: 4px; color: var(--text-secondary); font-size: 13px; }
.header-actions { display: flex; align-items: center; gap: 12px; }
.search-wrap { position: relative; }
.header-search { width: 340px; }
.search-panel {
  position: absolute;
  top: calc(100% + 10px);
  left: 0;
  z-index: 20;
  width: 100%;
  border: 1px solid var(--border-color);
  border-radius: 18px;
  background: var(--bg-panel);
  box-shadow: 0 14px 40px rgba(15, 23, 42, 0.12);
  overflow: hidden;
}
.search-section + .search-section { border-top: 1px solid var(--border-color); }
.section-label { padding: 12px 14px 6px; font-size: 12px; color: var(--text-tertiary); }
.search-item {
  width: 100%;
  border: 0;
  background: transparent;
  padding: 12px 14px;
  text-align: left;
  cursor: pointer;
  display: flex;
  justify-content: space-between;
  gap: 12px;
}
.search-item:hover { background: var(--bg-input); }
.search-item strong { color: var(--text-primary); }
.search-item span { color: var(--text-secondary); font-size: 12px; }
.search-item.primary { color: var(--primary); font-weight: 600; }
.icon-button {
  width: 42px;
  height: 42px;
  font-size: 18px;
  color: var(--text-primary);
  border: 1px solid var(--border-color);
  background: linear-gradient(180deg, var(--bg-panel), var(--bg-input));
  box-shadow: 0 10px 24px rgba(15, 23, 42, 0.08);
}
.user-entry { display: flex; align-items: center; gap: 10px; padding: 8px 12px; box-shadow: none; cursor: pointer; }
.user-entry img { width: 40px; height: 40px; border-radius: 12px; }
.user-entry div div { font-size: 12px; color: var(--text-tertiary); }
.layout-content { margin-top: 18px; }
.notice-list { display: flex; flex-direction: column; gap: 14px; }
.notice-card { padding: 18px; display: flex; gap: 14px; }
.notice-icon {
  width: 44px;
  height: 44px;
  border-radius: 14px;
  display: grid;
  place-items: center;
  font-weight: 700;
  color: white;
  flex-shrink: 0;
}
.notice-icon.info { background: linear-gradient(135deg, #2f6bff, #5aa2ff); }
.notice-icon.success { background: linear-gradient(135deg, #10b981, #34d399); }
.notice-icon.warning { background: linear-gradient(135deg, #f59e0b, #fbbf24); }
.notice-icon.primary { background: linear-gradient(135deg, #6366f1, #818cf8); }
.notice-body { min-width: 0; flex: 1; }
.notice-head { display: flex; justify-content: space-between; gap: 12px; }
.notice-card p { margin: 10px 0 0; color: var(--text-secondary); line-height: 1.7; }
</style>
