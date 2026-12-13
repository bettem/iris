import { errorId, hintId } from './describedBy'
import styles from './Field.module.scss'
import type { FieldProps } from './types'

export function Field({ id, label, optional, hint, error, labelHidden, compact, className, children }: FieldProps) {
  return (
    <div className={[styles.field, compact && styles.compact, className].filter(Boolean).join(' ')}>
      <label htmlFor={id} className={labelHidden ? styles.hiddenLabel : styles.label}>
        {label}
        {optional && <span className={styles.optional}> (optional)</span>}
      </label>
      {children}
      {hint && (
        <p id={hintId(id)} className={styles.hint}>
          {hint}
        </p>
      )}
      {error && (
        <p id={errorId(id)} className={styles.error}>
          {error}
        </p>
      )}
    </div>
  )
}
