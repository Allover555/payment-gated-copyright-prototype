export function formatDate(value?: string | number | Date | null) {
  if (!value) return '-'
  const date = value instanceof Date ? value : new Date(value)
  if (Number.isNaN(date.getTime())) return String(value).replace('T', ' ')

  return new Intl.DateTimeFormat('zh-CN', {
    year: 'numeric',
    month: '2-digit',
    day: '2-digit',
    hour: '2-digit',
    minute: '2-digit',
  })
    .format(date)
    .replace(/\//g, '-')
}

export function formatDateOnly(value?: string | number | Date | null) {
  if (!value) return '-'
  const date = value instanceof Date ? value : new Date(value)
  if (Number.isNaN(date.getTime())) return String(value)

  return new Intl.DateTimeFormat('zh-CN', {
    year: 'numeric',
    month: '2-digit',
    day: '2-digit',
  })
    .format(date)
    .replace(/\//g, '-')
}

export function formatMoney(value?: string | number | null) {
  const amount = Number(value ?? 0)
  return new Intl.NumberFormat('zh-CN', {
    style: 'currency',
    currency: 'CNY',
    minimumFractionDigits: 2,
  }).format(Number.isFinite(amount) ? amount : 0)
}

export function shortHash(value?: string | null, head = 10, tail = 6) {
  if (!value) return '-'
  return value.length > head + tail + 1 ? `${value.slice(0, head)}...${value.slice(-tail)}` : value
}

export function matchKeyword(row: Record<string, any>, keyword: string, keys: string[]) {
  const q = keyword.trim().toLowerCase()
  if (!q) return true
  return keys.some((key) => String(row[key] ?? '').toLowerCase().includes(q))
}
