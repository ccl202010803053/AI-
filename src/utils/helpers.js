import dayjs from 'dayjs'

export const wait = (ms = 300) => new Promise((resolve) => setTimeout(resolve, ms))

export function uid(prefix = 'id') {
  return `${prefix}_${Math.random().toString(36).slice(2, 10)}`
}

export function groupByDateLabel(items, field = 'updatedAt') {
  const now = dayjs()
  const groups = {
    today: [],
    recent: [],
    earlier: []
  }
  items.forEach((item) => {
    const date = dayjs(item[field])
    if (date.isSame(now, 'day')) groups.today.push(item)
    else if (now.diff(date, 'day') <= 7) groups.recent.push(item)
    else groups.earlier.push(item)
  })
  return groups
}

export function downloadText(filename, content) {
  const blob = new Blob([content], { type: 'text/markdown;charset=utf-8' })
  const url = URL.createObjectURL(blob)
  const link = document.createElement('a')
  link.href = url
  link.download = filename
  link.click()
  URL.revokeObjectURL(url)
}
