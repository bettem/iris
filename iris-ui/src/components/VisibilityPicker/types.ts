export const VISIBILITIES = ['public', 'unlisted', 'private'] as const

export type Visibility = (typeof VISIBILITIES)[number]

export type VisibilityPickerProps = {
  name: string
  value: Visibility
  onChange: (value: Visibility) => void
  className?: string
}
