import type { ReactNode } from 'react'

export type FieldProps = {
  id: string
  label: ReactNode
  optional?: boolean
  hint?: ReactNode
  error?: string
  labelHidden?: boolean
  compact?: boolean
  className?: string
  children: ReactNode
}
