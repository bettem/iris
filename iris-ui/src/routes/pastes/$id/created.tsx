import { createFileRoute, Navigate, useRouterState } from '@tanstack/react-router'
import { LinkButton } from '@/components/LinkButton'
import { Page } from '@/components/Page'
import { PasteCreatedCard } from '@/components/PasteCreatedCard'
import { timeUntil } from '@/lib/format'
import { visibilityLabel } from '@/lib/visibility'

export const Route = createFileRoute('/pastes/$id/created')({
  head: () => ({ meta: [{ title: 'Paste created · iris' }] }),
  component: CreatedPage,
})

function CreatedPage() {
  const { id } = Route.useParams()
  const created = useRouterState({ select: (state) => state.location.state.created })

  if (!created || created.id !== id) {
    return <Navigate to="/pastes/$id" params={{ id }} replace />
  }

  const languages = [...new Set(created.languages)]
  const url = `${window.location.origin}/pastes/${created.id}`

  return (
    <Page width="narrow">
      <PasteCreatedCard
        name={created.name}
        url={url}
        details={[
          { label: 'Visibility', value: visibilityLabel(created.visibility) },
          { label: 'Expires', value: timeUntil(created.expiresAt) },
          { label: 'Files', value: `${created.languages.length} (${languages.join(', ')})` },
        ]}
        actions={
          <>
            <LinkButton to="/pastes/$id" params={{ id: created.id }} variant="primary">
              View paste
            </LinkButton>
            <LinkButton to="/">New paste</LinkButton>
          </>
        }
      />
    </Page>
  )
}
