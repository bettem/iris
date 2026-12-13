import type { ComponentPropsWithRef } from 'react'
import styles from './TextInput.module.scss'

type TextInputProps = ComponentPropsWithRef<'input'> & {
  invalid?: boolean
  mono?: boolean
}

export function TextInput({ invalid, mono, className, ...props }: TextInputProps) {
  return (
    <input
      type="text"
      {...props}
      aria-invalid={invalid || undefined}
      className={[styles.input, mono && styles.mono, className].filter(Boolean).join(' ')}
    />
  )
}
