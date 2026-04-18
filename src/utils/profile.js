export const PROFILE_THEME_OPTIONS = ["light", "dark"]
export const PROFILE_NAME_MIN = 2
export const PROFILE_NAME_MAX = 20
export const PROFILE_BIO_MAX = 200
export const PROFILE_AVATAR_MAX_SIZE_MB = 2
export const PROFILE_AVATAR_ACCEPT_TYPES = [
  "image/jpeg",
  "image/png",
  "image/webp",
]

export function isValidTheme(theme) {
  return PROFILE_THEME_OPTIONS.includes(theme)
}

export function isValidHttpUrl(value) {
  if (!value) return true

  try {
    const url = new URL(value)
    return ["http:", "https:"].includes(url.protocol)
  } catch (error) {
    return false
  }
}

export function validateAvatarFile(file) {
  if (!file) {
    return { valid: false, message: "请选择头像文件" }
  }

  if (!PROFILE_AVATAR_ACCEPT_TYPES.includes(file.type)) {
    return { valid: false, message: "头像仅支持 JPG、PNG、WebP 格式" }
  }

  const sizeLimit = PROFILE_AVATAR_MAX_SIZE_MB * 1024 * 1024
  if (file.size > sizeLimit) {
    return {
      valid: false,
      message: `头像大小不能超过 ${PROFILE_AVATAR_MAX_SIZE_MB}MB`,
    }
  }

  return { valid: true, message: "" }
}

export function normalizeProfileForm(form = {}) {
  return {
    name: form.name || "",
    role: form.role || "",
    team: form.team || "",
    avatar: form.avatar || "",
    bio: form.bio || "",
    defaultModel: form.defaultModel || "",
    theme: form.theme || "light",
  }
}

export function hasProfileChanges(form, initialForm) {
  return (
    JSON.stringify(normalizeProfileForm(form)) !==
    JSON.stringify(normalizeProfileForm(initialForm))
  )
}
