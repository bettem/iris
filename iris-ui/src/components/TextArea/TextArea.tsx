import type { ComponentPropsWithRef } from 'react'
import styles from './TextArea.module.scss'

type TextAreaProps = ComponentPropsWithRef<'textarea'> & {
  invalid?: boolean
}

export function TextArea({ invalid, className, ...props }: TextAreaProps) {
  return (
    <textarea
      spellCheck={false}
      {...props}
      aria-invalid={invalid || undefined}
      className={[styles.textarea, className].filter(Boolean).join(' ')}
    />
  )
}
