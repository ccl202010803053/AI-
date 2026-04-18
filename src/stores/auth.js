import { defineStore } from "pinia"
import { storage } from "@/utils/storage"
import { isTokenExpired } from "@/utils/jwt"
import { getProfileApi, loginApi, updateProfileApi } from "@/api/auth"
import { useAppStore } from "@/stores/app"

export const AUTH_KEY = "novadesk-auth"

function getAuthCache() {
  const localCache = storage.get(AUTH_KEY, null, "local")
  if (localCache) return { cache: localCache, remember: true }

  const sessionCache = storage.get(AUTH_KEY, null, "session")
  if (sessionCache) return { cache: sessionCache, remember: false }

  return { cache: null, remember: false }
}

export const useAuthStore = defineStore("auth", {
  state: () => ({
    token: "",
    user: null,
    remember: false,
    restored: false,
  }),
  getters: {
    isLoggedIn: (state) => Boolean(state.token) && !isTokenExpired(state.token),
  },
  actions: {
    restore() {
      const { cache, remember } = getAuthCache()

      this.restored = true

      if (!cache?.token || isTokenExpired(cache.token)) {
        this.logout()
        return
      }

      this.token = cache.token
      this.user = cache.user || null
      this.remember = remember
    },
    persist() {
      storage.remove(AUTH_KEY, "local")
      storage.remove(AUTH_KEY, "session")

      if (!this.token) return

      storage.set(
        AUTH_KEY,
        { token: this.token, user: this.user },
        this.remember ? "local" : "session",
      )
    },
    syncTheme(user) {
      if (!user?.theme) return
      useAppStore().syncThemeFromUser(user.theme)
    },
    async login(payload) {
      const { remember = false, ...loginPayload } = payload
      const result = await loginApi(loginPayload)

      this.token = result.token
      this.user = result.user
      this.remember = Boolean(remember)
      this.restored = true
      this.persist()
      this.syncTheme(this.user)
    },
    async fetchProfile() {
      this.user = await getProfileApi()
      this.persist()
      this.syncTheme(this.user)
    },
    async updateProfile(payload) {
      const nextUser = await updateProfileApi(payload)
      this.user = { ...this.user, ...nextUser }
      this.persist()
      this.syncTheme(this.user)
      return this.user
    },
    logout() {
      this.token = ""
      this.user = null
      this.remember = false
      this.restored = true
      storage.remove(AUTH_KEY, "local")
      storage.remove(AUTH_KEY, "session")
    },
  },
})
