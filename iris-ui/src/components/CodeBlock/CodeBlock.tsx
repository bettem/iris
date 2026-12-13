import { useMemo } from 'react'
import styles from './CodeBlock.module.scss'
import { highlightLines } from './highlight'

type CodeBlockProps = {
  code: string
  language?: string | null
}

export function CodeBlock({ code, language }: CodeBlockProps) {
  const lines = useMemo(() => highlightLines(code, language), [code, language])

  return (
    <div className={styles.scroller}>
      <div className={styles.lines}>
        {lines.map((html, index) => (
          <div key={index} className={styles.line}>
            <span aria-hidden="true" className={styles.number}>
              {index + 1}
            </span>
            <code className={styles.code} dangerouslySetInnerHTML={{ __html: html }} />
          </div>
        ))}
      </div>
    </div>
  )
}
