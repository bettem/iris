import { Card } from '@/components/Card'
import { CopyButton } from '@/components/CopyButton'
import { hintId } from '@/components/Field'
import { Icon } from '@/components/Icon'
import { TextInput } from '@/components/TextInput'
import styles from './PasteCreatedCard.module.scss'
import type { PasteCreatedCardProps } from './types'

export function PasteCreatedCard({ name, url, details, actions }: PasteCreatedCardProps) {
  return (
    <Card className={styles.card}>
      <div className={styles.heading}>
        <span className={styles.check}>
          <Icon name="check" size={20} strokeWidth={2.5} />
        </span>
        <h1 className={styles.title}>Paste created</h1>
      </div>

      <div className={styles.name}>
        <span className={styles.caption}>Its name is</span>
        <span className={styles.nameValue}>{name}</span>
      </div>

      <div className={styles.link}>
        <label htmlFor="paste-link" className={styles.label}>
          Link
        </label>
        <div className={styles.linkRow}>
          <TextInput id="paste-link" readOnly mono value={url} aria-describedby={hintId('paste-link')} />
          <CopyButton text={url} subject="link" />
        </div>
        <p id={hintId('paste-link')} className={styles.caption}>
          The link uses a random ID, so nobody can find it from the name alone.
        </p>
      </div>

      <dl className={styles.details}>
        {details.map((detail) => (
          <div key={detail.label} className={styles.detail}>
            <dt className={styles.caption}>{detail.label}</dt>
            <dd className={styles.detailValue}>{detail.value}</dd>
          </div>
        ))}
      </dl>

      <div className={styles.actions}>{actions}</div>
    </Card>
  )
}
