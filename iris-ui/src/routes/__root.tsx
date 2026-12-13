import type { QueryClient } from '@tanstack/react-query'
import { createRootRouteWithContext, HeadContent, Outlet } from '@tanstack/react-router'
import { NuqsAdapter } from 'nuqs/adapters/tanstack-router'
import { AppHeader } from '@/components/AppHeader'
import { LinkButton } from '@/components/LinkButton'
import { Notice } from '@/components/Notice'
import { Page } from '@/components/Page'
import { ThemeProvider } from '@/components/ThemeProvider'

export const Route = createRootRouteWithContext<{ queryClient: QueryClient }>()({
  head: () => ({ meta: [{ title: 'iris' }] }),
  component: RootLayout,
  notFoundComponent: NotFound,
})

function RootLayout() {
  return (
    <NuqsAdapter>
      <ThemeProvider>
        <HeadContent />
        <AppHeader />
        <Outlet />
      </ThemeProvider>
    </NuqsAdapter>
  )
}

function NotFound() {
  return (
    <Page width="narrow">
      <Notice title="Page not found">That page doesn't exist.</Notice>
      <LinkButton to="/" variant="primary">
        New paste
      </LinkButton>
    </Page>
  )
}
