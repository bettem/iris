import { RadioCard } from '@/components/RadioCard'
import styles from './VisibilityPicker.module.scss'
import type { Visibility, VisibilityPickerProps } from './types'

const OPTIONS: { value: Visibility; title: string; description: string }[] = [
  { value: 'public', title: 'Public', description: 'Listed in Browse and search.' },
  { value: 'unlisted', title: 'Unlisted', description: 'Hidden from Browse. Anyone with the link can view it.' },
  { value: 'private', title: 'Private', description: 'Hidden from Browse. A password is needed to view it.' },
]

export function VisibilityPicker({ name, value, onChange, className }: VisibilityPickerProps) {
  return (
    <fieldset className={[styles.fieldset, className].filter(Boolean).join(' ')}>
      <legend className={styles.legend}>Visibility</legend>
      {OPTIONS.map((option) => (
        <RadioCard
          key={option.value}
          name={name}
          value={option.value}
          checked={value === option.value}
          onChange={() => onChange(option.value)}
          title={option.title}
          description={option.description}
        />
      ))}
    </fieldset>
  )
}
