import { marked } from "marked"
import hljs from "highlight.js"
import "highlight.js/styles/github-dark.css"

const MARKDOWN_CACHE_LIMIT = 80
const markdownCache = new Map()

const renderer = new marked.Renderer()
renderer.code = ({ text, lang }) => {
  const language = lang || "text"
  const highlighted =
    lang && hljs.getLanguage(lang)
      ? hljs.highlight(text, { language: lang }).value
      : hljs.highlightAuto(text).value

  return `
    <div class="code-block">
      <div class="code-block__header">
        <span>${language}</span>
        <button class="code-copy-btn" data-code="${encodeURIComponent(text)}">复制代码</button>
      </div>
      <pre><code class="hljs language-${language}">${highlighted}</code></pre>
    </div>
  `
}

marked.setOptions({
  gfm: true,
  breaks: true,
})

function rememberMarkdown(content, html) {
  if (markdownCache.has(content)) {
    markdownCache.delete(content)
  }

  markdownCache.set(content, html)

  if (markdownCache.size <= MARKDOWN_CACHE_LIMIT) return

  const oldestKey = markdownCache.keys().next().value
  markdownCache.delete(oldestKey)
}

export function renderMarkdown(content = "") {
  if (!content) return ""

  const cached = markdownCache.get(content)
  if (cached) {
    markdownCache.delete(content)
    markdownCache.set(content, cached)
    return cached
  }

  const html = marked.parse(content, { renderer })
  rememberMarkdown(content, html)
  return html
}
