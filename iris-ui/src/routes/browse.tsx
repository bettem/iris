import { keepPreviousData, useQuery } from '@tanstack/react-query'
import { createFileRoute, Link } from '@tanstack/react-router'
import { listPublicPastesOptions } from '@/client/@tanstack/react-query.gen'
import { Notice } from '@/components/Notice'
import { Page } from '@/components/Page'
import { PageTitle } from '@/components/PageTitle'
import { PasteSearch, usePasteSearchQuery } from '@/components/PasteSearch'
import { PasteTable } from '@/components/PasteTable'
import { countLabel } from '@/lib/format'
import { problemMessage } from '@/lib/problem'
import { useNow } from '@/lib/useNow'

export const Route = createFileRoute('/browse')({
  head: () => ({ meta: [{ title: 'Public pastes · iris' }] }),
  component: BrowsePage,
})

function BrowsePage() {
  const [q] = usePasteSearchQuery()
  const now = useNow()
  const pastes = useQuery({
    ...listPublicPastesOptions({ query: q ? { q } : undefined }),
    placeholderData: keepPreviousData,
  })
  const rows = pastes.data ?? []

  return (
    <Page>
      <PageTitle description="Only public pastes appear here. Unlisted and private ones never do.">
        Public pastes
      </PageTitle>
      <PasteSearch />
      {pastes.isPending ? (
        <Notice title="Loading public pastes…" busy />
      ) : pastes.isError ? (
        <Notice title="Couldn't load public pastes" tone="error">
          {problemMessage(pastes.error, 'Check your connection and try again.')}
        </Notice>
      ) : (
        <PasteTable
          rows={rows}
          now={now}
          summary={
            q
              ? `${countLabel(rows.length, 'result')} for “${q}”`
              : `${countLabel(rows.length, 'public paste')}, newest first`
          }
          renderName={(row) => (
            <Link to="/pastes/$id" params={{ id: row.id }}>
              {row.name}
            </Link>
          )}
          empty={
            <Notice title={q ? `No public pastes match “${q}”` : 'No public pastes yet'}>
              {q ? 'Try a different word, or check the spelling.' : 'Create one and choose Public to list it here.'}
            </Notice>
          }
        />
      )}
    </Page>
  )
}
