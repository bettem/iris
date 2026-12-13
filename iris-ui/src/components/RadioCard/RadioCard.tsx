import styles from './RadioCard.module.scss'
import type { RadioCardProps } from './types'

export function RadioCard({ title, description, className, ...inputProps }: RadioCardProps) {
  return (
    <label className={[styles.card, className].filter(Boolean).join(' ')}>
      <input type="radio" className={styles.radio} {...inputProps} />
      <span className={styles.text}>
        <span className={styles.title}>{title}</span>
        {description && <span className={styles.description}>{description}</span>}
      </span>
    </label>
  )
}
