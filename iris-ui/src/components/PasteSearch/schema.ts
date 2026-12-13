import { z } from 'zod'

export const MAX_SEARCH_LENGTH = 100

export const pasteSearchSchema = z.object({
  q: z.string().max(MAX_SEARCH_LENGTH, `Keep the search to ${MAX_SEARCH_LENGTH} characters or fewer.`),
})

export type PasteSearchValues = z.infer<typeof pasteSearchSchema>
