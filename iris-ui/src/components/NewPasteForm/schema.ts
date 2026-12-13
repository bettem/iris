import { z } from 'zod'
import { VISIBILITIES } from '@/components/VisibilityPicker'
import { LANGUAGES } from '@/lib/languages'

export const MAX_FILES = 20

const MAX_MINUTES = 2_147_483_647
const LANGUAGE_IDS = LANGUAGES.map((language) => language.id) as [string, ...string[]]

export const pasteFileSchema = z.object({
  title: z.string().trim().max(255, 'Keep the title to 255 characters or fewer.'),
  language: z.enum(LANGUAGE_IDS),
  content: z.string().refine((content) => content.trim().length > 0, 'Add some text to this file, or remove it.'),
})

export const newPasteSchema = z
  .object({
    files: z
      .array(pasteFileSchema)
      .min(1, 'Add at least one file.')
      .max(MAX_FILES, `A paste can have at most ${MAX_FILES} files.`),
    visibility: z.enum(VISIBILITIES),
    password: z.string(),
    expiry: z
      .string()
      .refine(
        (minutes) =>
          minutes === '' || (/^\d+$/.test(minutes) && Number(minutes) >= 1 && Number(minutes) <= MAX_MINUTES),
        'Enter a whole number of minutes, at least 1, or leave it empty to never expire.',
      ),
  })
  .refine((values) => values.visibility !== 'private' || values.password.length > 0, {
    path: ['password'],
    error: 'Private pastes need a password.',
    when: (payload) => (payload.value as { visibility?: unknown } | undefined)?.visibility === 'private',
  })

export function emptyFile(): z.input<typeof pasteFileSchema> {
  return { title: '', language: 'text', content: '' }
}
