import styles from './FileNav.module.scss'
import type { FileNavProps } from './types'

export function FileNav({ files }: FileNavProps) {
  return (
    <nav aria-label="Files in this paste" className={styles.nav}>
      {files.map((file) => (
        <a key={file.anchor} href={`#${file.anchor}`} className={styles.link}>
          <span className={styles.title}>{file.title}</span>
          <span className={styles.language}>{file.language}</span>
        </a>
      ))}
    </nav>
  )
}
