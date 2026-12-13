import type { AnchorHTMLAttributes, ButtonHTMLAttributes, ReactNode, Ref } from 'react'
import type { IconName } from '@/components/Icon'

export type ButtonVariant = 'primary' | 'secondary' | 'danger' | 'dashed'

type ButtonOwnProps = {
  variant?: ButtonVariant
  icon?: IconName
  fullWidth?: boolean
  children: ReactNode
}

export type ButtonAsButtonProps = ButtonOwnProps &
  Omit<ButtonHTMLAttributes<HTMLButtonElement>, 'children'> & {
    href?: undefined
    ref?: Ref<HTMLButtonElement>
  }

export type ButtonAsAnchorProps = ButtonOwnProps &
  Omit<AnchorHTMLAttributes<HTMLAnchorElement>, 'children'> & {
    href: string
    ref?: Ref<HTMLAnchorElement>
  }

export type ButtonProps = ButtonAsButtonProps | ButtonAsAnchorProps
