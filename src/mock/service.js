import dayjs from 'dayjs'
import { storage } from '@/utils/storage'
import { uid, wait } from '@/utils/helpers'
import { createSeedDatabase } from './seed'

const DB_KEY = 'novadesk-mock-db'

function ensureDb() {
  const db = storage.get(DB_KEY)
  if (db) return db
  const seed = createSeedDatabase()
  storage.set(DB_KEY, seed)
  return seed
}

function saveDb(db) {
  storage.set(DB_KEY, db)
  return db
}

function normalizeModel(model, models = ['qwen2.5:7b-instruct']) {
  if (model && models.includes(model)) return model
  return models[0]
}

function tokenize(text = '') {
  return text
    .toLowerCase()
    .replace(/[^\u4e00-\u9fa5a-z0-9]+/g, ' ')
    .split(/\s+/)
    .filter((item) => item && item.length > 1)
}

function extractSearchTerms(text = '') {
  const normalized = text.toLowerCase().replace(/[^\u4e00-\u9fa5a-z0-9]+/g, ' ').trim()
  const baseTerms = normalized.split(/\s+/).filter((item) => item && item.length > 1)
  const chineseOnly = normalized.replace(/[^一-龥]/g, '')
  const grams = []
  for (let size = 2; size <= 4; size += 1) {
    for (let index = 0; index <= chineseOnly.length - size; index += 1) {
      grams.push(chineseOnly.slice(index, index + size))
    }
  }
  return [...new Set([...baseTerms, ...grams])]
}

function createChunksFromText(text = '', fallback = '') {
  const source = (text || fallback || '').replace(/\n+/g, '\n').trim()
  const blocks = source
    .split(/\n|[。！？；;]|(?<=\.)\s+/)
    .map((item) => item.trim())
    .filter(Boolean)
  const merged = []
  let current = ''
  blocks.forEach((block) => {
    if ((current + block).length < 120) current = `${current}${current ? ' ' : ''}${block}`
    else {
      if (current) merged.push(current)
      current = block
    }
  })
  if (current) merged.push(current)
  return (merged.length ? merged : [fallback || '暂无文档内容']).slice(0, 8).map((content, index) => ({
    id: uid('chunk'),
    title: `片段 ${index + 1}`,
    content,
    page: index + 1,
    tokens: tokenize(content)
  }))
}

function scoreChunk(promptTokens, doc, chunk) {
  const titleText = [doc.name, doc.category].join(' ')
  const bodyText = [doc.description, chunk.content].join(' ')
  const normalizedTitle = titleText.toLowerCase().replace(/[^\u4e00-\u9fa5a-z0-9]+/g, ' ')
  const normalizedBody = bodyText.toLowerCase().replace(/[^\u4e00-\u9fa5a-z0-9]+/g, ' ')
  const haystack = new Set([...tokenize(doc.name), ...tokenize(doc.category), ...tokenize(doc.description), ...(chunk.tokens || tokenize(chunk.content))])
  const matched = [...new Set(promptTokens.filter((token) => haystack.has(token) || normalizedTitle.includes(token) || normalizedBody.includes(token)))]
  const titleHits = matched.filter((token) => normalizedTitle.includes(token)).length
  const coverage = promptTokens.length ? matched.length / promptTokens.length : 0
  const titleBoost = promptTokens.length ? titleHits / promptTokens.length : 0
  const score = Number(Math.min(coverage * 0.8 + titleBoost * 0.2, 1).toFixed(2))
  return {
    matched,
    coverage: Number(coverage.toFixed(2)),
    titleBoost: Number(titleBoost.toFixed(2)),
    score
  }
}

export function resetMockDb() {
  storage.remove(DB_KEY)
  return ensureDb()
}

export async function login(params) {
  await wait(300)
  const db = ensureDb()
  if (params.account === db.user.account && params.password === db.user.password) {
    return { token: 'mock-token', user: { ...db.user, password: undefined } }
  }
  throw new Error('账号或密码错误，请使用 demo@novadesk.ai / 123456 登录。')
}

export async function getProfile() {
  await wait(160)
  const db = ensureDb()
  db.user.defaultModel = normalizeModel(db.user.defaultModel, db.models)
  saveDb(db)
  return { ...db.user, password: undefined }
}

export async function updateProfile(payload) {
  await wait(200)
  const db = ensureDb()
  db.user = { ...db.user, ...payload }
  saveDb(db)
  return { ...db.user, password: undefined }
}

export async function getConversations() {
  await wait(260)
  const db = ensureDb()
  db.conversations = db.conversations.map((item) => ({ ...item, model: normalizeModel(item.model, db.models) }))
  saveDb(db)
  return db.conversations.sort((a, b) => {
    if (a.pinned !== b.pinned) return a.pinned ? -1 : 1
    return dayjs(b.updatedAt).valueOf() - dayjs(a.updatedAt).valueOf()
  })
}

export async function saveConversation(conversation) {
  await wait(140)
  const db = ensureDb()
  const index = db.conversations.findIndex((item) => item.id === conversation.id)
  if (index > -1) db.conversations[index] = conversation
  else db.conversations.unshift(conversation)
  saveDb(db)
  return conversation
}

export async function deleteConversation(id) {
  await wait(160)
  const db = ensureDb()
  db.conversations = db.conversations.filter((item) => item.id !== id)
  saveDb(db)
  return true
}

export async function getRecommendedQuestions() {
  await wait(100)
  return ensureDb().recommendedQuestions
}

export async function getPromptTemplates() {
  await wait(100)
  return ensureDb().promptTemplates
}

export async function getModels() {
  await wait(100)
  try {
    const response = await fetch('http://127.0.0.1:11434/api/tags')
    const result = await response.json()
    const models = (result.models || []).map((item) => item.name).filter(Boolean)
    if (models.length) {
      const db = ensureDb()
      db.models = models
      db.user.defaultModel = normalizeModel(db.user.defaultModel, models)
      saveDb(db)
      return models
    }
  } catch (error) {
    // ignore and fall back to local cache
  }
  return ensureDb().models
}

export async function buildKnowledgePayload({ conversation, prompt }) {
  await wait(80)
  const db = ensureDb()
  const promptTokens = extractSearchTerms(prompt)
  const candidates = db.documents
    .filter((doc) => doc.status === 'available')
    .flatMap((doc) =>
      (doc.chunks || []).map((chunk) => {
        const result = scoreChunk(promptTokens, doc, chunk)
        return { doc, chunk, ...result }
      })
    )
    .filter((item) => item.matched.length > 0 && item.score > 0)
    .sort((a, b) => b.score - a.score)
    .slice(0, 4)

  conversation.linkedKnowledgeIds = [...new Set(candidates.map((item) => item.doc.id))]
  const sources = candidates.map((item) => {
    item.doc.hitCount += 1
    return {
      sourceId: `${item.doc.id}_${item.chunk.id}`,
      title: item.doc.name,
      snippet: item.chunk.content,
      score: item.score,
      scoreDetail: `覆盖率 ${(item.coverage * 100).toFixed(0)}%，标题加权 ${(item.titleBoost * 100).toFixed(0)}%`,
      updatedAt: item.doc.updatedAt,
      category: item.doc.category,
      page: item.chunk.page,
      type: item.doc.type,
      matchedKeywords: item.matched
    }
  })
  saveDb(db)
  return {
    sources,
    context: candidates
      .map((item, index) => `资料 ${index + 1}：${item.doc.name}\n分类：${item.doc.category}\n命中关键词：${item.matched.join('、')}\n片段：\n- ${item.chunk.content}`)
      .join('\n\n'),
    tokens: 300 + Math.round(Math.random() * 160)
  }
}

export async function getDocuments(params = {}) {
  await wait(220)
  const db = ensureDb()
  const { keyword = '', category = '', status = '', page = 1, pageSize = 8 } = params
  const filtered = db.documents.filter((doc) => {
    const hitKeyword = !keyword || `${doc.name}${doc.description}${doc.rawContent}`.toLowerCase().includes(keyword.toLowerCase())
    const hitCategory = !category || doc.category === category
    const hitStatus = !status || doc.status === status
    return hitKeyword && hitCategory && hitStatus
  })
  const start = (page - 1) * pageSize
  return {
    list: filtered.slice(start, start + pageSize),
    total: filtered.length,
    categories: [...new Set(db.documents.map((doc) => doc.category))]
  }
}

export async function getDocumentById(id) {
  await wait(120)
  return ensureDb().documents.find((item) => item.id === id)
}

export async function uploadDocument(payload) {
  await wait(220)
  const db = ensureDb()
  const rawContent = payload.content || `${payload.name} 主要涉及 ${payload.category} 场景。${payload.description || '该文档覆盖业务流程、关键配置、操作规范与常见问题。'}`
  const chunks = createChunksFromText(rawContent, payload.description)
  const doc = {
    id: uid('doc'),
    name: payload.name,
    category: payload.category,
    type: payload.type,
    size: payload.size || '2.6 MB',
    status: 'processing',
    uploadTime: new Date().toISOString(),
    updatedAt: new Date().toISOString(),
    chunkCount: chunks.length,
    hitCount: 0,
    description: payload.description || '新上传的知识文档，等待解析完成。',
    rawContent,
    tags: ['新文档', payload.category],
    chunks
  }
  db.documents.unshift(doc)
  saveDb(db)
  setTimeout(() => {
    const next = ensureDb()
    const target = next.documents.find((item) => item.id === doc.id)
    if (target) {
      target.status = 'available'
      target.updatedAt = new Date().toISOString()
      saveDb(next)
    }
  }, 1800)
  return doc
}

export async function removeDocument(id) {
  await wait(140)
  const db = ensureDb()
  db.documents = db.documents.filter((item) => item.id !== id)
  saveDb(db)
  return true
}

export async function getDashboardData() {
  await wait(240)
  const db = ensureDb()
  const allAssistant = db.conversations.flatMap((item) => item.messages).filter((item) => item.role === 'assistant')
  const liked = allAssistant.filter((item) => item.feedback === 'like').length
  return {
    stats: {
      totalConversations: db.conversations.length,
      todayQuestions: db.conversations.flatMap((item) => item.messages).filter((item) => item.role === 'user' && dayjs(item.createdAt).isSame(dayjs(), 'day')).length,
      documentCount: db.documents.length,
      responseTime: '1.8s',
      hitRate: '91.6%',
      satisfaction: `${Math.round((liked / (allAssistant.length || 1)) * 100)}%`
    },
    trend: Array.from({ length: 7 }).map((_, index) => ({ date: dayjs().subtract(6 - index, 'day').format('MM-DD'), value: 18 + ((index * 7) % 13) })),
    categoryStats: [...new Set(db.documents.map((item) => item.category))].map((category) => ({ category, count: db.documents.filter((item) => item.category === category).length })),
    hotDocuments: db.documents.slice().sort((a, b) => b.hitCount - a.hitCount).slice(0, 5),
    hotQuestions: db.conversations.flatMap((item) => item.messages.filter((msg) => msg.role === 'user').map((msg) => ({ title: msg.content, count: 20 + Math.round(Math.random() * 40) }))).slice(0, 5),
    recentConversations: db.conversations.slice(0, 6),
    announcements: db.announcements
  }
}

export async function getAnnouncements() {
  await wait(120)
  return ensureDb().announcements
}
