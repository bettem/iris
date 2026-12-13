import { strToU8, zipSync } from 'fflate'
import { languageExtension } from './languages'

export type ZipEntry = {
  sequence: number
  title?: string | null
  language?: string | null
  content: string
}

function baseName(entry: ZipEntry): string {
  const title = entry.title?.replace(/[\\/:*?"<>|]+/g, '-').trim()
  return title || `file-${entry.sequence}${languageExtension(entry.language)}`
}

function uniqueNames(entries: readonly ZipEntry[]): string[] {
  const used = new Set<string>()
  return entries.map((entry) => {
    const name = baseName(entry)
    let candidate = name
    for (let n = 2; used.has(candidate.toLowerCase()); n++) {
      const dot = name.lastIndexOf('.')
      candidate = dot > 0 ? `${name.slice(0, dot)} (${n})${name.slice(dot)}` : `${name} (${n})`
    }
    used.add(candidate.toLowerCase())
    return candidate
  })
}

export function downloadZip(zipName: string, entries: readonly ZipEntry[]): void {
  const names = uniqueNames(entries)
  const archive = zipSync(Object.fromEntries(entries.map((entry, i) => [names[i], strToU8(entry.content)])))
  const url = URL.createObjectURL(new Blob([new Uint8Array(archive)], { type: 'application/zip' }))
  const link = document.createElement('a')
  link.href = url
  link.download = zipName
  link.click()
  setTimeout(() => URL.revokeObjectURL(url), 0)
}
