import { createApp } from "vue"
import { createPinia } from "pinia"
import ElementPlus from "element-plus"
import "element-plus/dist/index.css"
import * as ElementPlusIconsVue from "@element-plus/icons-vue"
import App from "./App.vue"
import router from "./router"
import { registerHttpAuth } from "./api/http"
import { useAppStore } from "./stores/app"
import { useAuthStore } from "./stores/auth"
import "./styles/index.css"

const app = createApp(App)
const pinia = createPinia()

app.use(pinia)

Object.entries(ElementPlusIconsVue).forEach(([name, component]) => {
  app.component(name, component)
})

const authStore = useAuthStore()
const appStore = useAppStore()

authStore.restore()
appStore.restore(authStore.user?.theme)
appStore.applyTheme()

registerHttpAuth({
  getToken: () => authStore.token,
  onUnauthorized: () => {
    const currentPath = router.currentRoute.value?.fullPath || "/chat"

    authStore.logout()

    if (router.currentRoute.value?.path === "/login") return

    router.replace({
      path: "/login",
      query: currentPath.startsWith("/") ? { redirect: currentPath } : {},
    })
  },
})

app.use(router)
app.use(ElementPlus)
app.mount("#app")
