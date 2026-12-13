import { Badge } from '@/components/Badge'
import { Button } from '@/components/Button'
import { CodeBlock } from '@/components/CodeBlock'
import { CopyButton } from '@/components/CopyButton'
import { countLabel } from '@/lib/format'
import { languageLabel } from '@/lib/languages'
import styles from './FileSection.module.scss'
import type { FileSectionProps } from './types'

function lineCount(content: string): number {
  if (!content) return 0
  const lines = content.split('\n').length
  return content.endsWith('\n') ? lines - 1 : lines
}

function openRaw(content: string) {
  const url = URL.createObjectURL(new Blob([content], { type: 'text/plain;charset=utf-8' }))
  window.open(url, '_blank', 'noopener')
  setTimeout(() => URL.revokeObjectURL(url), 60_000)
}

export function FileSection({ anchor, title, language, content, rawHref }: FileSectionProps) {
  return (
    <section id={anchor} aria-label={title} className={styles.section}>
      <div className={styles.header}>
        <div className={styles.meta}>
          <h2 className={styles.title}>{title}</h2>
          <Badge>{languageLabel(language)}</Badge>
          <span className={styles.lines}>{countLabel(lineCount(content), 'line')}</span>
        </div>
        <div className={styles.actions}>
          <CopyButton text={content} subject={title} withIcon compact />
          {rawHref ? (
            <Button
              href={rawHref}
              target="_blank"
              rel="noreferrer"
              aria-label={`Raw text of ${title}`}
              className={styles.raw}
            >
              Raw
            </Button>
          ) : (
            <Button onClick={() => openRaw(content)} aria-label={`Raw text of ${title}`} className={styles.raw}>
              Raw
            </Button>
          )}
        </div>
      </div>
      <CodeBlock code={content} language={language} />
    </section>
  )
}
