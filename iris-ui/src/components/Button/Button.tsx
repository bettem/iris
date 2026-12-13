import type { AnchorHTMLAttributes, ButtonHTMLAttributes } from 'react'
import { Icon } from '@/components/Icon'
import styles from './Button.module.scss'
import type { ButtonProps } from './types'

export function Button({ variant = 'secondary', icon, fullWidth, className, children, ...rest }: ButtonProps) {
  const classes = [styles.button, styles[variant], fullWidth && styles.fullWidth, className].filter(Boolean).join(' ')
  const content = (
    <>
      {icon && <Icon name={icon} size={variant === 'dashed' ? 18 : 16} strokeWidth={variant === 'dashed' ? 2.2 : 2} />}
      {children}
    </>
  )

  if (typeof rest.href === 'string') {
    return (
      <a {...(rest as AnchorHTMLAttributes<HTMLAnchorElement>)} className={classes}>
        {content}
      </a>
    )
  }

  const { type = 'button', ...buttonProps } = rest as ButtonHTMLAttributes<HTMLButtonElement>
  return (
    <button type={type} {...buttonProps} className={classes}>
      {content}
    </button>
  )
}
