import { parseAsString, useQueryState } from 'nuqs'

export const pasteSearchParsers = {
  q: parseAsString.withDefault(''),
}

export function usePasteSearchQuery() {
  return useQueryState('q', pasteSearchParsers.q)
}
