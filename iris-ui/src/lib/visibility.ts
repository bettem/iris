export type ApiVisibility = 'PUBLIC' | 'UNLISTED' | 'PRIVATE'

const LABELS: Record<ApiVisibility, string> = {
  PUBLIC: 'Public',
  UNLISTED: 'Unlisted',
  PRIVATE: 'Private',
}

export function visibilityLabel(visibility: ApiVisibility): string {
  return LABELS[visibility]
}
