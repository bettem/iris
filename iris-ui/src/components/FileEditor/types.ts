import type { UseFormRegisterReturn } from 'react-hook-form'
import type { SelectOption } from '@/components/Select'

export type FileEditorErrors = {
  title?: string
  content?: string
}

export type FileEditorProps = {
  id: string
  number: number
  fileTitle?: string
  titleField: UseFormRegisterReturn
  languageField: UseFormRegisterReturn
  contentField: UseFormRegisterReturn
  languageOptions: readonly SelectOption[]
  errors?: FileEditorErrors
  onRemove?: () => void
}
