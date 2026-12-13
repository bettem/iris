import { QueryClient } from '@tanstack/react-query'
import { createRouter } from '@tanstack/react-router'
import type { ApiVisibility } from '@/lib/visibility'
import { problemStatus } from '@/lib/problem'
import { routeTree } from './routeTree.gen'

export type CreatedPaste = {
  id: string
  name: string
  visibility: ApiVisibility
  expiresAt?: string | null
  languages: string[]
}

export const queryClient = new QueryClient({
  defaultOptions: {
    queries: {
      retry: (failureCount, error) => {
        const status = problemStatus(error)
        return (status === undefined || status >= 500) && failureCount < 2
      },
    },
  },
})

export const router = createRouter({
  routeTree,
  context: { queryClient },
  defaultPreload: 'intent',
  scrollRestoration: true,
})

declare module '@tanstack/react-router' {
  interface Register {
    router: typeof router
  }
}

declare module '@tanstack/history' {
  interface HistoryState {
    created?: CreatedPaste
  }
}
