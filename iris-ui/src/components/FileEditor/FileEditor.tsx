import { Button } from '@/components/Button'
import { describedBy, errorId, Field } from '@/components/Field'
import { Select } from '@/components/Select'
import { TextArea } from '@/components/TextArea'
import { TextInput } from '@/components/TextInput'
import { VisuallyHidden } from '@/components/VisuallyHidden'
import styles from './FileEditor.module.scss'
import type { FileEditorProps } from './types'

export function FileEditor({
  id,
  number,
  fileTitle,
  titleField,
  languageField,
  contentField,
  languageOptions,
  errors,
  onRemove,
}: FileEditorProps) {
  const label = `File ${number}${fileTitle ? ` (${fileTitle})` : ''}`
  const titleId = `${id}-title`
  const languageId = `${id}-language`
  const contentId = `${id}-content`

  return (
    <div role="group" aria-label={label} className={styles.editor}>
      <div className={styles.toolbar}>
        <span aria-hidden="true" className={styles.number}>
          {number}
        </span>
        <Field id={titleId} label="Title" optional compact error={errors?.title} className={styles.title}>
          <TextInput
            id={titleId}
            placeholder="e.g. retry.py"
            invalid={!!errors?.title}
            aria-describedby={describedBy(titleId, { error: errors?.title })}
            {...titleField}
          />
        </Field>
        <Field id={languageId} label="Language" compact className={styles.language}>
          <Select id={languageId} options={languageOptions} {...languageField} />
        </Field>
        {onRemove && (
          <Button
            variant="danger"
            icon="trash"
            onClick={onRemove}
            aria-label={`Remove ${label}`}
            className={styles.remove}
          >
            Remove
          </Button>
        )}
      </div>
      <label htmlFor={contentId}>
        <VisuallyHidden>Content of {label}</VisuallyHidden>
      </label>
      <TextArea
        id={contentId}
        placeholder="Paste or type your text here…"
        invalid={!!errors?.content}
        aria-describedby={describedBy(contentId, { error: errors?.content })}
        {...contentField}
      />
      {errors?.content && (
        <p id={errorId(contentId)} className={styles.error}>
          {errors.content}
        </p>
      )}
    </div>
  )
}
