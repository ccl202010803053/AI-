function normalizeBase64(value) {
  const normalized = value.replace(/-/g, "+").replace(/_/g, "/")
  const padding = normalized.length % 4

  if (!padding) return normalized
  return `${normalized}${"=".repeat(4 - padding)}`
}

function decodeBase64Url(value) {
  const decoded = atob(normalizeBase64(value))
  const bytes = Uint8Array.from(decoded, (char) => char.charCodeAt(0))

  return new TextDecoder().decode(bytes)
}

export function parseJwt(token) {
  try {
    if (!token || typeof token !== "string") return null

    const [, payload] = token.split(".")
    if (!payload) return null

    return JSON.parse(decodeBase64Url(payload))
  } catch (error) {
    return null
  }
}

export function isTokenExpired(token) {
  const payload = parseJwt(token)

  if (!payload?.exp) return true

  return payload.exp * 1000 <= Date.now()
}
