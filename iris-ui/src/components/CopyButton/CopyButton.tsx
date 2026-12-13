import { useEffect, useState } from 'react'
import { Button } from '@/components/Button'
import styles from './CopyButton.module.scss'

type CopyButtonProps = {
  text: string
  subject?: string
  withIcon?: boolean
  compact?: boolean
}

export function CopyButton({ text, subject, withIcon, compact }: CopyButtonProps) {
  const [copied, setCopied] = useState(false)

  useEffect(() => {
    if (!copied) return
    const timer = setTimeout(() => setCopied(false), 2000)
    return () => clearTimeout(timer)
  }, [copied])

  const copy = async () => {
    try {
      await navigator.clipboard.writeText(text)
      setCopied(true)
    } catch {
      setCopied(false)
    }
  }

  const label = copied ? 'Copied' : 'Copy'
  return (
    <Button
      icon={withIcon ? 'copy' : undefined}
      onClick={copy}
      aria-label={subject ? `${label} ${subject}` : undefined}
      className={compact ? styles.compact : styles.wide}
    >
      <span aria-live="polite">{label}</span>
    </Button>
  )
}
