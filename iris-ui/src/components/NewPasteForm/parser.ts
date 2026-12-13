import { createParser, parseAsStringLiteral } from 'nuqs'
import { VISIBILITIES } from '@/components/VisibilityPicker'

export type ExpiryParam = number | 'never'

export const parseAsExpiry = createParser<ExpiryParam>({
  parse: (value) => {
    if (value === 'never') return 'never'
    return /^\d+$/.test(value) && Number(value) > 0 ? Number(value) : null
  },
  serialize: (value) => String(value),
})

export const newPasteParsers = {
  visibility: parseAsStringLiteral(VISIBILITIES).withDefault('public'),
  expires: parseAsExpiry.withDefault(60),
}

export function expiryFromParam(param: ExpiryParam): string {
  return param === 'never' ? '' : String(param)
}

export function expiryToParam(minutes: string): ExpiryParam | null {
  if (minutes === '') return 'never'
  const value = Number(minutes)
  return Number.isInteger(value) && value > 0 ? value : null
}
