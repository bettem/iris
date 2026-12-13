import styles from './Logo.module.scss'

type LogoProps = {
  size?: number
  className?: string
}

const QUILL_BARBS = [
  'M23.4 31.4 L25.2 43.6',
  'M27.8 28.8 L29.4 40.1',
  'M32.1 26.2 L33.7 36.7',
  'M36.5 23.6 L37.9 33.2',
  'M40.9 21.0 L42.1 29.8',
  'M45.3 18.4 L46.3 26.3',
  'M49.6 15.8 L50.6 22.9',
  'M54.0 13.2 L54.8 19.4',
]

export function Logo({ size = 30, className }: LogoProps) {
  return (
    <svg className={className} width={size} height={size} viewBox="0 0 64 64" aria-hidden="true" focusable="false">
      <path d="M17 25 C29 15 43 9 58 6 L59 16 C47 24 33 35 21 47 Z" fill="#c9962b" />
      <g className={styles.barbs} strokeWidth="0.9" strokeLinecap="round">
        {QUILL_BARBS.map((d) => (
          <path key={d} d={d} />
        ))}
      </g>
      <path d="M17 25 C29 15 43 9 58 6 L58.4 10.6 C45 16 32 25 19 34 Z" fill="#2a9d8f" />
      <path d="M17 25 C29 15 43 9 58 6 L58.2 8 C45 12 31 20 18 29.5 Z" fill="#1f3f7a" />
      <path d="M13 22 L20 22 C21 32 21.5 46 22.5 59 L11.5 59 C12 46 12 32 13 22 Z" fill="#e2cfa0" />
      <rect x="12.4" y="33" width="8.4" height="2.2" fill="#c9962b" />
      <rect x="15.1" y="18" width="2.8" height="5" fill="#b5532c" />
      <circle cx="17" cy="15" r="4.5" fill="#b5532c" />
      <path d="M21.1 14.5 L22.9 16.6 L20.9 17.2 Z" fill="#b5532c" />
      <path
        className={styles.hair}
        d="M12.1 13 C12.1 9.5 14.5 8 17.3 8.2 C19.9 8.4 21.7 10 21.7 12.4 L18.1 12.6 L18.3 21.5 L11.9 22 Z"
      />
      <rect x="11.9" y="11.2" width="10" height="1.4" fill="#c9962b" />
    </svg>
  )
}
