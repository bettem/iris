export type FileNavItem = {
  anchor: string
  title: string
  language: string
}

export type FileNavProps = {
  files: readonly FileNavItem[]
}
