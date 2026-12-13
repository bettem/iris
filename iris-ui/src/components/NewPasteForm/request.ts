import type { CreatePasteRequest } from '@/client'
import { PLAIN_TEXT } from '@/lib/languages'
import type { NewPasteValues } from './types'

export function toCreatePasteRequest(values: NewPasteValues): CreatePasteRequest {
  return {
    files: values.files.map((file, index) => ({
      sequence: index + 1,
      title: file.title || undefined,
      language: file.language === PLAIN_TEXT ? undefined : file.language,
      content: file.content,
    })),
    visibility: values.visibility === 'public' ? 'PUBLIC' : values.visibility === 'unlisted' ? 'UNLISTED' : 'PRIVATE',
    password: values.visibility === 'private' ? values.password : undefined,
    expirationMinutes: values.expiry === '' ? undefined : Number(values.expiry),
  }
}
