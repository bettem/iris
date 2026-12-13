import { Button } from '@/components/Button'
import { Icon, type IconName } from '@/components/Icon'
import { countLabel, expiresSoon, formatBytes, timeAgo, timeUntil } from '@/lib/format'
import { visibilityLabel, type ApiVisibility } from '@/lib/visibility'
import styles from './PasteHeader.module.scss'
import type { PasteHeaderProps } from './types'

const VISIBILITY_ICONS: Record<ApiVisibility, IconName> = {
  PUBLIC: 'globe',
  UNLISTED: 'link',
  PRIVATE: 'lock',
}

export function PasteHeader({
  name,
  fileCount,
  visibility,
  createdAt,
  expiresAt,
  size,
  onDownload,
  now,
}: PasteHeaderProps) {
  const soon = expiresSoon(expiresAt, now)

  return (
    <div className={styles.header}>
      <div className={styles.top}>
        <div className={styles.titles}>
          <h1 className={styles.name}>{name}</h1>
          <p className={styles.count}>{countLabel(fileCount, 'file')}</p>
        </div>
        <Button icon="download" onClick={onDownload}>
          Download all (.zip)
        </Button>
      </div>
      <ul aria-label="Paste details" className={styles.details}>
        <li className={styles.detail}>
          <Icon name={VISIBILITY_ICONS[visibility]} size={14} />
          {visibilityLabel(visibility)}
        </li>
        <li>Created {timeAgo(createdAt, now).toLowerCase()}</li>
        <li className={soon ? styles.soon : styles.detail}>
          <Icon name="clock" size={14} />
          {expiresAt ? `Expires ${timeUntil(expiresAt, now).toLowerCase()}` : 'Never expires'}
        </li>
        <li>{formatBytes(size)} in total</li>
      </ul>
    </div>
  )
}
