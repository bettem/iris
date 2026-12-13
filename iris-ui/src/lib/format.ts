const MINUTE = 60_000
const HOUR = 60 * MINUTE
const DAY = 24 * HOUR

export function formatBytes(bytes: number): string {
  if (bytes < 1024) return `${bytes} B`
  if (bytes < 1024 * 1024) return `${(bytes / 1024).toFixed(1)} KB`
  return `${(bytes / (1024 * 1024)).toFixed(1)} MB`
}

export function timeAgo(iso: string, now = Date.now()): string {
  const elapsed = now - new Date(iso).getTime()
  if (elapsed < MINUTE) return 'Just now'
  if (elapsed < HOUR) return `${Math.floor(elapsed / MINUTE)} min ago`
  if (elapsed < DAY) return `${Math.floor(elapsed / HOUR)} hr ago`
  if (elapsed < 2 * DAY) return 'Yesterday'
  return new Intl.DateTimeFormat(undefined, { day: 'numeric', month: 'short', year: 'numeric' }).format(new Date(iso))
}

export function timeUntil(iso: string | null | undefined, now = Date.now()): string {
  if (!iso) return 'Never'
  const remaining = new Date(iso).getTime() - now
  if (remaining <= 0) return 'Expired'
  if (remaining < HOUR) return `In ${Math.max(1, Math.round(remaining / MINUTE))} min`
  if (remaining < DAY) return `In ${Math.round(remaining / HOUR)} hr`
  const days = Math.round(remaining / DAY)
  return `In ${days} ${days === 1 ? 'day' : 'days'}`
}

export function expiresSoon(iso: string | null | undefined, now = Date.now()): boolean {
  return !!iso && new Date(iso).getTime() - now < 15 * MINUTE
}

export function countLabel(count: number, singular: string, plural = `${singular}s`): string {
  return `${count} ${count === 1 ? singular : plural}`
}

export function utf8Size(text: string): number {
  return new TextEncoder().encode(text).length
}
