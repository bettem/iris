export type ExpiryPreset = {
  label: string
  minutes: string
}

export type ExpiryPickerProps = {
  id: string
  value: string
  onChange: (minutes: string) => void
  onBlur?: () => void
  error?: string
  presets?: readonly ExpiryPreset[]
  className?: string
}
