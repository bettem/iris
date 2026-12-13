import { createLink } from '@tanstack/react-router'
import { Button, type ButtonProps } from '@/components/Button'

type AnchorButtonProps = Extract<ButtonProps, { href: string }>

function AnchorButton({ href = '', ...props }: Omit<AnchorButtonProps, 'href'> & { href?: string }) {
  return <Button href={href} {...props} />
}

export const LinkButton = createLink(AnchorButton)
