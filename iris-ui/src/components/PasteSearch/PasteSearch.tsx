import { zodResolver } from '@hookform/resolvers/zod'
import { useEffect } from 'react'
import { useForm, useWatch } from 'react-hook-form'
import { describedBy, errorId } from '@/components/Field'
import { Icon } from '@/components/Icon'
import { TextInput } from '@/components/TextInput'
import { VisuallyHidden } from '@/components/VisuallyHidden'
import styles from './PasteSearch.module.scss'
import { usePasteSearchQuery } from './parser'
import { pasteSearchSchema, type PasteSearchValues } from './schema'

const DEBOUNCE_MS = 250

export function PasteSearch() {
  const [query, setQuery] = usePasteSearchQuery()
  const {
    register,
    handleSubmit,
    trigger,
    control,
    formState: { errors },
  } = useForm<PasteSearchValues>({
    resolver: zodResolver(pasteSearchSchema),
    mode: 'onChange',
    defaultValues: { q: query },
  })
  const typed = useWatch({ control, name: 'q' })

  useEffect(() => {
    const timer = setTimeout(async () => {
      if (await trigger('q')) void setQuery(typed.trim() || null)
    }, DEBOUNCE_MS)
    return () => clearTimeout(timer)
  }, [typed, trigger, setQuery])

  const submit = handleSubmit((values) => setQuery(values.q.trim() || null))

  return (
    <form role="search" className={styles.search} onSubmit={submit}>
      <label htmlFor="paste-search">
        <VisuallyHidden>Search public pastes</VisuallyHidden>
      </label>
      <Icon name="search" className={styles.icon} />
      <TextInput
        id="paste-search"
        type="search"
        placeholder="Search by name, file title or language"
        invalid={!!errors.q}
        aria-describedby={describedBy('paste-search', { error: errors.q })}
        className={styles.input}
        {...register('q')}
      />
      {errors.q && (
        <p id={errorId('paste-search')} className={styles.error}>
          {errors.q.message}
        </p>
      )}
    </form>
  )
}
