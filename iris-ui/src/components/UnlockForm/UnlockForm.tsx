import { zodResolver } from '@hookform/resolvers/zod'
import { useQueryStates } from 'nuqs'
import { useForm } from 'react-hook-form'
import { Button } from '@/components/Button'
import { Card } from '@/components/Card'
import { describedBy, errorId } from '@/components/Field'
import { Icon } from '@/components/Icon'
import { TextInput } from '@/components/TextInput'
import { unlockParsers } from './parser'
import { unlockSchema, type UnlockValues } from './schema'
import styles from './UnlockForm.module.scss'
import type { UnlockFormProps } from './types'

export function UnlockForm({ onSubmit, error, submitting }: UnlockFormProps) {
  const [{ reveal }, setParams] = useQueryStates(unlockParsers)
  const {
    register,
    handleSubmit,
    formState: { errors },
  } = useForm<UnlockValues>({ resolver: zodResolver(unlockSchema), defaultValues: { password: '' } })
  const message = errors.password?.message ?? error

  return (
    <Card>
      <form className={styles.form} onSubmit={handleSubmit((values) => onSubmit(values.password))} noValidate>
        <span className={styles.lock}>
          <Icon name="lock" size={20} />
        </span>
        <div className={styles.intro}>
          <h1 className={styles.title}>This paste is private</h1>
          <p className={styles.lead}>Enter the password to open it.</p>
        </div>
        <div className={styles.field}>
          <label htmlFor="unlock-password" className={styles.label}>
            Password
          </label>
          <div className={styles.row}>
            <TextInput
              id="unlock-password"
              type={reveal ? 'text' : 'password'}
              autoComplete="current-password"
              autoFocus
              invalid={!!message}
              aria-describedby={describedBy('unlock-password', { error: message })}
              {...register('password')}
            />
            <Button
              aria-pressed={reveal}
              onClick={() => setParams({ reveal: !reveal || null })}
              className={styles.toggle}
            >
              {reveal ? 'Hide' : 'Show'}
            </Button>
          </div>
          {message && (
            <p id={errorId('unlock-password')} className={styles.error}>
              {message}
            </p>
          )}
        </div>
        <Button type="submit" variant="primary" disabled={submitting} fullWidth>
          {submitting ? 'Opening…' : 'Open paste'}
        </Button>
      </form>
    </Card>
  )
}
