import type { ReactNode } from 'react'
import styles from './Page.module.scss'

type PageProps = {
  width?: 'wide' | 'narrow' | 'tight'
  children: ReactNode
}

export function Page({ width = 'wide', children }: PageProps) {
  return <main className={[styles.page, styles[width]].join(' ')}>{children}</main>
}
