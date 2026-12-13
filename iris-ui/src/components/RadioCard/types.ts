import type { ComponentPropsWithRef, ReactNode } from 'react'

export type RadioCardProps = Omit<ComponentPropsWithRef<'input'>, 'type' | 'title'> & {
  title: ReactNode
  description?: ReactNode
}
