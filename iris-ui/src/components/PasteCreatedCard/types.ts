import type { ReactNode } from 'react'

export type PasteCreatedDetail = {
  label: string
  value: string
}

export type PasteCreatedCardProps = {
  name: string
  url: string
  details: readonly PasteCreatedDetail[]
  actions: ReactNode
}
