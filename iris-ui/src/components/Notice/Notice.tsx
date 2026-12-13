import type { ReactNode } from 'react'
import styles from './Notice.module.scss'

type NoticeProps = {
  title: ReactNode
  children?: ReactNode
  tone?: 'neutral' | 'error'
  busy?: boolean
}

export function Notice({ title, children, tone = 'neutral', busy }: NoticeProps) {
  return (
    <div className={styles.notice} role={tone === 'error' ? 'alert' : 'status'} aria-busy={busy || undefined}>
      <span className={tone === 'error' ? styles.errorTitle : styles.title}>{title}</span>
      {children && <span className={styles.body}>{children}</span>}
    </div>
  )
}
