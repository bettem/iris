import { zodResolver } from '@hookform/resolvers/zod'
import { useQueryStates } from 'nuqs'
import { Controller, useFieldArray, useForm, useWatch } from 'react-hook-form'
import { Button } from '@/components/Button'
import { ExpiryPicker } from '@/components/ExpiryPicker'
import { describedBy, Field } from '@/components/Field'
import { FileEditor } from '@/components/FileEditor'
import { TextInput } from '@/components/TextInput'
import { VisibilityPicker } from '@/components/VisibilityPicker'
import { countLabel } from '@/lib/format'
import { LANGUAGES } from '@/lib/languages'
import styles from './NewPasteForm.module.scss'
import { expiryFromParam, expiryToParam, newPasteParsers } from './parser'
import { emptyFile, MAX_FILES, newPasteSchema } from './schema'
import type { NewPasteFormProps, NewPasteInput, NewPasteValues } from './types'

const LANGUAGE_OPTIONS = LANGUAGES.map((language) => ({ value: language.id, label: language.label }))

export function NewPasteForm({ onSubmit, error }: NewPasteFormProps) {
  const [params, setParams] = useQueryStates(newPasteParsers)
  const {
    register,
    control,
    handleSubmit,
    formState: { errors, isSubmitting },
  } = useForm<NewPasteInput, unknown, NewPasteValues>({
    resolver: zodResolver(newPasteSchema),
    mode: 'onTouched',
    defaultValues: {
      files: [emptyFile()],
      visibility: params.visibility,
      password: '',
      expiry: expiryFromParam(params.expires),
    },
  })
  const { fields, append, remove } = useFieldArray({ control, name: 'files' })
  const visibility = useWatch({ control, name: 'visibility' })
  const titles = useWatch({ control, name: 'files' }).map((file) => file.title.trim())
  const atLimit = fields.length >= MAX_FILES
  const filesError = errors.files?.root?.message ?? errors.files?.message

  return (
    <form className={styles.form} onSubmit={handleSubmit(onSubmit)} noValidate>
      <section aria-labelledby="files-heading" className={styles.files}>
        <div className={styles.filesHeader}>
          <h2 id="files-heading" className={styles.heading}>
            Files
          </h2>
          <span className={styles.count}>{countLabel(fields.length, 'file')}</span>
        </div>
        {fields.map((field, index) => (
          <FileEditor
            key={field.id}
            id={`file-${field.id}`}
            number={index + 1}
            fileTitle={titles[index]}
            titleField={register(`files.${index}.title`)}
            languageField={register(`files.${index}.language`)}
            contentField={register(`files.${index}.content`)}
            languageOptions={LANGUAGE_OPTIONS}
            errors={{
              title: errors.files?.[index]?.title?.message,
              content: errors.files?.[index]?.content?.message,
            }}
            onRemove={fields.length > 1 ? () => remove(index) : undefined}
          />
        ))}
        {filesError && <p className={styles.error}>{filesError}</p>}
        <Button variant="dashed" icon="plus" onClick={() => append(emptyFile())} disabled={atLimit}>
          Add another file
        </Button>
        {atLimit && <p className={styles.hint}>A paste can have up to {MAX_FILES} files.</p>}
      </section>

      <div className={styles.settings}>
        <Controller
          control={control}
          name="visibility"
          render={({ field }) => (
            <VisibilityPicker
              name={field.name}
              value={field.value}
              onChange={(value) => {
                field.onChange(value)
                void setParams({ visibility: value })
              }}
              className={styles.setting}
            />
          )}
        />
        <Controller
          control={control}
          name="expiry"
          render={({ field, fieldState }) => (
            <ExpiryPicker
              id="expiry"
              value={field.value}
              onChange={(minutes) => {
                field.onChange(minutes)
                const param = expiryToParam(minutes)
                if (param !== null) void setParams({ expires: param })
              }}
              onBlur={field.onBlur}
              error={fieldState.error?.message}
              className={styles.setting}
            />
          )}
        />
      </div>

      {visibility === 'private' && (
        <Field
          id="password"
          label="Password"
          hint="Needed to open this paste. It can't be recovered, so keep it somewhere safe."
          error={errors.password?.message}
          className={styles.password}
        >
          <TextInput
            id="password"
            type="password"
            autoComplete="new-password"
            invalid={!!errors.password}
            aria-describedby={describedBy('password', { hint: true, error: errors.password })}
            {...register('password')}
          />
        </Field>
      )}

      {error && (
        <p role="alert" className={styles.error}>
          {error}
        </p>
      )}

      <div className={styles.footer}>
        <Button type="submit" variant="primary" disabled={isSubmitting}>
          {isSubmitting ? 'Creating…' : 'Create paste'}
        </Button>
        <span className={styles.hint}>You'll get a generated name, like amber-otter, and a unique link.</span>
      </div>
    </form>
  )
}
