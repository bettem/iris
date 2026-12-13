import type { ComponentPropsWithRef } from 'react'
import styles from './Chip.module.scss'

type ChipProps = Omit<ComponentPropsWithRef<'button'>, 'type' | 'aria-pressed'> & {
  pressed: boolean
}

export function Chip({ pressed, className, ...props }: ChipProps) {
  return (
    <button
      type="button"
      aria-pressed={pressed}
      className={[styles.chip, className].filter(Boolean).join(' ')}
      {...props}
    />
  )
}
