const storageMap = {
  local: () => window.localStorage,
  session: () => window.sessionStorage,
}

function resolveStorage(mode = "local") {
  return storageMap[mode]?.() || window.localStorage
}

export const storage = {
  get(key, fallback = null, mode = "local") {
    try {
      const value = resolveStorage(mode).getItem(key)
      return value ? JSON.parse(value) : fallback
    } catch (error) {
      return fallback
    }
  },
  set(key, value, mode = "local") {
    resolveStorage(mode).setItem(key, JSON.stringify(value))
  },
  remove(key, mode = "local") {
    resolveStorage(mode).removeItem(key)
  },
}
