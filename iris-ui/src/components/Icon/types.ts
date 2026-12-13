export type IconName =
  'check' | 'clock' | 'copy' | 'download' | 'globe' | 'link' | 'lock' | 'moon' | 'plus' | 'search' | 'sun' | 'trash'

export type IconProps = {
  name: IconName
  size?: number
  strokeWidth?: number
  label?: string
  className?: string
}
