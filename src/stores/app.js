import { defineStore } from "pinia"
import { storage } from "@/utils/storage"
import { getAnnouncementsApi } from "@/api/dashboard"
import { isValidTheme } from "@/utils/profile"

const APP_KEY = "novadesk-app"
const DEFAULT_THEME = "light"

function resolveTheme(theme, fallback = DEFAULT_THEME) {
  return isValidTheme(theme) ? theme : fallback
}

export const useAppStore = defineStore("app", {
  state: () => ({
    theme: DEFAULT_THEME,
    pageTitle: "智能对话",
    notifications: [],
  }),
  actions: {
    restore(preferredTheme) {
      const cache = storage.get(APP_KEY, {})
      const cachedTheme = resolveTheme(cache.theme, DEFAULT_THEME)
      this.theme = resolveTheme(preferredTheme, cachedTheme)
    },
    persist() {
      storage.set(APP_KEY, { theme: this.theme })
    },
    applyTheme() {
      document.documentElement.setAttribute("data-theme", this.theme)
    },
    setTheme(theme, options = {}) {
      const { persist = true } = options
      this.theme = resolveTheme(theme, this.theme)
      this.applyTheme()
      if (persist) {
        this.persist()
      }
    },
    toggleTheme(next, options = {}) {
      const target = next || (this.theme === "light" ? "dark" : "light")
      this.setTheme(target, options)
    },
    syncThemeFromUser(userTheme) {
      this.setTheme(resolveTheme(userTheme, this.theme))
    },
    setPageTitle(title) {
      this.pageTitle = title
    },
    async fetchNotifications() {
      this.notifications = await getAnnouncementsApi()
    },
  },
})
