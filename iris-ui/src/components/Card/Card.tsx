import type { ComponentPropsWithoutRef } from 'react'
import styles from './Card.module.scss'

type CardProps = ComponentPropsWithoutRef<'div'> & {
  padding?: 'none' | 'lg'
}

export function Card({ padding = 'lg', className, ...props }: CardProps) {
  return <div className={[styles.card, styles[padding], className].filter(Boolean).join(' ')} {...props} />
}
