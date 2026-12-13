import { Badge } from '@/components/Badge'
import { expiresSoon, formatBytes, timeAgo, timeUntil } from '@/lib/format'
import { languageLabel } from '@/lib/languages'
import styles from './PasteTable.module.scss'
import type { PasteTableProps, PasteTableRow } from './types'

function fileList(row: PasteTableRow): string | undefined {
  if (!row.files.some((file) => file.title)) return undefined
  return row.files.map((file) => file.title || 'Untitled').join(', ')
}

function languages(row: PasteTableRow): string[] {
  return [...new Set(row.files.map((file) => languageLabel(file.language)))]
}

function CellLabel({ children }: { children: string }) {
  return (
    <span aria-hidden="true" className={styles.cellLabel}>
      {children}
    </span>
  )
}

export function PasteTable({ rows, renderName, summary, empty, now }: PasteTableProps) {
  return (
    <div className={styles.wrap}>
      {summary && (
        <p aria-live="polite" className={styles.summary}>
          {summary}
        </p>
      )}
      <div className={styles.frame}>
        <div role="table" aria-label="Public pastes" className={styles.table}>
          <div role="rowgroup" className={styles.head}>
            <div role="row" className={styles.row}>
              <span role="columnheader" className={styles.paste}>
                Paste and files
              </span>
              <span role="columnheader" className={styles.languages}>
                Languages
              </span>
              <span role="columnheader" className={styles.size}>
                Size
              </span>
              <span role="columnheader" className={styles.created}>
                Created
              </span>
              <span role="columnheader" className={styles.expires}>
                Expires
              </span>
            </div>
          </div>
          <div role="rowgroup" className={styles.body}>
            {rows.map((row) => {
              const files = fileList(row)
              const soon = expiresSoon(row.expiresAt, now)
              return (
                <div role="row" key={row.id} className={styles.row}>
                  <div role="rowheader" className={styles.paste}>
                    <span className={styles.name}>{renderName(row)}</span>
                    <span className={files ? styles.files : styles.untitled}>{files ?? 'Untitled'}</span>
                  </div>
                  <div role="cell" className={styles.languages}>
                    {languages(row).map((language) => (
                      <Badge key={language}>{language}</Badge>
                    ))}
                  </div>
                  <div role="cell" className={styles.size}>
                    <CellLabel>Size</CellLabel>
                    {formatBytes(row.size)}
                  </div>
                  <div role="cell" className={styles.created}>
                    <CellLabel>Created</CellLabel>
                    {timeAgo(row.createdAt, now)}
                  </div>
                  <div role="cell" className={[styles.expires, soon && styles.soon].filter(Boolean).join(' ')}>
                    <CellLabel>Expires</CellLabel>
                    {timeUntil(row.expiresAt, now)}
                  </div>
                </div>
              )
            })}
          </div>
        </div>
        {rows.length === 0 && empty}
      </div>
    </div>
  )
}
