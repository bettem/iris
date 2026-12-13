import type { ComponentPropsWithRef } from 'react'

export type SelectOption = {
  value: string
  label: string
}

export type SelectProps = Omit<ComponentPropsWithRef<'select'>, 'children'> & {
  options: readonly SelectOption[]
  invalid?: boolean
}
