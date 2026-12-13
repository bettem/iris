import type { ReactNode } from 'react'
import styles from './PageTitle.module.scss'

type PageTitleProps = {
  children: ReactNode
  description?: ReactNode
}

export function PageTitle({ children, description }: PageTitleProps) {
  return (
    <div className={styles.wrap}>
      <h1 className={styles.title}>{children}</h1>
      {description && <p className={styles.description}>{description}</p>}
    </div>
  )
}
