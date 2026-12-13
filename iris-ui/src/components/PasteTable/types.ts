import type { ReactNode } from 'react'

export type PasteTableFile = {
  title?: string | null
  language?: string | null
}

export type PasteTableRow = {
  id: string
  name: string
  files: readonly PasteTableFile[]
  size: number
  createdAt: string
  expiresAt?: string | null
}

export type PasteTableProps = {
  rows: readonly PasteTableRow[]
  renderName: (row: PasteTableRow) => ReactNode
  summary?: ReactNode
  empty?: ReactNode
  now: number
}
