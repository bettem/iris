import type { ApiVisibility } from '@/lib/visibility'

export type PasteHeaderProps = {
  name: string
  fileCount: number
  visibility: ApiVisibility
  createdAt: string
  expiresAt?: string | null
  size: number
  onDownload: () => void
  now: number
}
