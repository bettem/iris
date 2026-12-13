import { Link } from '@tanstack/react-router'
import { Logo } from '@/components/Logo'
import { ThemeToggle } from '@/components/ThemeToggle'
import styles from './AppHeader.module.scss'

export function AppHeader() {
  return (
    <header className={styles.header}>
      <div className={styles.inner}>
        <Link to="/" className={styles.brand}>
          <Logo />
          iris
        </Link>
        <nav aria-label="Main" className={styles.nav}>
          <Link
            to="/"
            className={styles.navLink}
            activeOptions={{ exact: true }}
            activeProps={{ className: styles.active }}
          >
            New paste
          </Link>
          <Link to="/browse" className={styles.navLink} activeProps={{ className: styles.active }}>
            Browse public
          </Link>
          <ThemeToggle />
        </nav>
      </div>
    </header>
  )
}
