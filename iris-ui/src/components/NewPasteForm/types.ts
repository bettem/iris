import type { z } from 'zod'
import type { newPasteSchema } from './schema'

export type NewPasteInput = z.input<typeof newPasteSchema>

export type NewPasteValues = z.output<typeof newPasteSchema>

export type NewPasteFormProps = {
  onSubmit: (values: NewPasteValues) => Promise<void> | void
  error?: string
}
