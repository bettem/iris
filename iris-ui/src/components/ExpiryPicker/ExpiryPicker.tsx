import { Chip } from '@/components/Chip'
import { errorId, hintId } from '@/components/Field'
import { TextInput } from '@/components/TextInput'
import styles from './ExpiryPicker.module.scss'
import type { ExpiryPickerProps, ExpiryPreset } from './types'

const DEFAULT_PRESETS: readonly ExpiryPreset[] = [
  { label: '10 min', minutes: '10' },
  { label: '1 hour', minutes: '60' },
  { label: '1 day', minutes: '1440' },
  { label: 'Never', minutes: '' },
]

function note(value: string): string {
  const minutes = Number(value)
  if (!value || !minutes) return 'Never expires. Leave the box empty to keep it forever.'
  return `Deleted ${minutes} ${minutes === 1 ? 'minute' : 'minutes'} after it is created.`
}

export function ExpiryPicker({
  id,
  value,
  onChange,
  onBlur,
  error,
  presets = DEFAULT_PRESETS,
  className,
}: ExpiryPickerProps) {
  return (
    <div className={[styles.picker, className].filter(Boolean).join(' ')}>
      <label htmlFor={id} className={styles.label}>
        Expires after
      </label>
      <div className={styles.row}>
        <TextInput
          id={id}
          inputMode="numeric"
          value={value}
          onChange={(event) => onChange(event.target.value.replace(/[^0-9]/g, ''))}
          onBlur={onBlur}
          placeholder="Never"
          invalid={!!error}
          aria-describedby={[hintId(id), error ? errorId(id) : null].filter(Boolean).join(' ')}
          className={styles.input}
        />
        <span className={styles.unit}>minutes</span>
      </div>
      <div role="group" aria-label="Quick picks" className={styles.presets}>
        {presets.map((preset) => (
          <Chip key={preset.label} pressed={value === preset.minutes} onClick={() => onChange(preset.minutes)}>
            {preset.label}
          </Chip>
        ))}
      </div>
      <p id={hintId(id)} className={styles.note}>
        {note(value)}
      </p>
      {error && (
        <p id={errorId(id)} className={styles.error}>
          {error}
        </p>
      )}
    </div>
  )
}
