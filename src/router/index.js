import { createRouter, createWebHashHistory } from "vue-router"
import { useAuthStore } from "@/stores/auth"
import { useAppStore } from "@/stores/app"

function resolveRedirectTarget(value, fallback = "/chat") {
  return typeof value === "string" && value.startsWith("/") ? value : fallback
}

const routes = [
  {
    path: "/login",
    name: "login",
    component: () => import("@/views/LoginView.vue"),
    meta: { public: true, title: "登录" },
  },
  {
    path: "/",
    component: () => import("@/layout/MainLayout.vue"),
    redirect: "/chat",
    children: [
      {
        path: "chat",
        name: "chat",
        component: () => import("@/views/ChatView.vue"),
        meta: { title: "智能对话" },
      },
      {
        path: "knowledge",
        name: "knowledge",
        component: () => import("@/views/KnowledgeBaseView.vue"),
        meta: { title: "知识库管理" },
      },
      {
        path: "dashboard",
        name: "dashboard",
        component: () => import("@/views/DashboardView.vue"),
        meta: { title: "数据概览" },
      },
      {
        path: "profile",
        name: "profile",
        component: () => import("@/views/ProfileView.vue"),
        meta: { title: "个人中心" },
      },
    ],
  },
]

const router = createRouter({
  history: createWebHashHistory(),
  routes,
})

router.beforeEach((to) => {
  const authStore = useAuthStore()
  const appStore = useAppStore()

  if (!authStore.restored) {
    authStore.restore()
  }

  if (authStore.token && !authStore.isLoggedIn) {
    authStore.logout()
  }

  appStore.setPageTitle(to.meta.title || "AI 对话知识库平台")

  if (!to.meta.public && !authStore.isLoggedIn) {
    return {
      path: "/login",
      query: { redirect: to.fullPath },
    }
  }

  if (to.path === "/login" && authStore.isLoggedIn) {
    return resolveRedirectTarget(to.query.redirect, "/chat")
  }

  return true
})

export default router
