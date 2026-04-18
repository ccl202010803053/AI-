import axios from "axios"
import { ElMessage } from "element-plus"
import { storage } from "@/utils/storage"

const AUTH_KEY = "novadesk-auth"

let authTokenResolver = null
let unauthorizedHandler = null
let isHandlingUnauthorized = false

function getStoredToken() {
  const localCache = storage.get(AUTH_KEY, null, "local")
  if (localCache?.token) return localCache.token

  const sessionCache = storage.get(AUTH_KEY, null, "session")
  return sessionCache?.token || ""
}

function resolveToken() {
  return authTokenResolver?.() || getStoredToken()
}

function clearAuthCache() {
  storage.remove(AUTH_KEY, "local")
  storage.remove(AUTH_KEY, "session")
}

function handleUnauthorized() {
  if (isHandlingUnauthorized) return

  isHandlingUnauthorized = true
  clearAuthCache()
  unauthorizedHandler?.()

  if (!window.location.hash.startsWith("#/login")) {
    ElMessage.warning("登录状态已失效，请重新登录")
  }

  window.setTimeout(() => {
    isHandlingUnauthorized = false
  }, 0)
}

export function registerHttpAuth(options = {}) {
  authTokenResolver = options.getToken || null
  unauthorizedHandler = options.onUnauthorized || null
}

const http = axios.create({
  baseURL: import.meta.env.VITE_API_BASE_URL || "http://127.0.0.1:8080",
  timeout: 15000,
})

http.interceptors.request.use((config) => {
  const token = resolveToken()

  if (token) {
    config.headers = config.headers || {}
    config.headers.Authorization = `Bearer ${token}`
  }

  return config
})

http.interceptors.response.use(
  (response) => {
    const payload = response.data
    if (payload?.code === 0) return payload.data
    const message = payload?.message || "Request failed"
    ElMessage.error(message)
    return Promise.reject(new Error(message))
  },
  (error) => {
    const status = error?.response?.status
    const message =
      error?.response?.data?.message || error.message || "Network error"

    if (status === 401) {
      handleUnauthorized()
      return Promise.reject(new Error(message || "Unauthorized"))
    }

    if (!/network error/i.test(message)) {
      ElMessage.error(message)
    }

    return Promise.reject(new Error(message))
  },
)

export default http
