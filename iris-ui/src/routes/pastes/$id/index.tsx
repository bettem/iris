import { useQuery } from '@tanstack/react-query'
import { createFileRoute } from '@tanstack/react-router'
import { useState } from 'react'
import type { PasteResponse } from '@/client'
import { getPasteOptions } from '@/client/@tanstack/react-query.gen'
import { FileNav } from '@/components/FileNav'
import { FileSection } from '@/components/FileSection'
import { LinkButton } from '@/components/LinkButton'
import { Notice } from '@/components/Notice'
import { Page } from '@/components/Page'
import { PasteHeader } from '@/components/PasteHeader'
import { UnlockForm } from '@/components/UnlockForm'
import { utf8Size } from '@/lib/format'
import { languageExtension, languageLabel } from '@/lib/languages'
import { problemMessage, problemStatus } from '@/lib/problem'
import { useNow } from '@/lib/useNow'
import { downloadZip } from '@/lib/zip'

export const Route = createFileRoute('/pastes/$id/')({
  head: () => ({ meta: [{ title: 'Paste · iris' }] }),
  component: ViewPastePage,
})

function ViewPastePage() {
  const { id } = Route.useParams()
  const [password, setPassword] = useState<string>()
  const paste = useQuery(
    getPasteOptions({ path: { id }, headers: password ? { 'X-Paste-Password': password } : undefined }),
  )
  const status = problemStatus(paste.error)

  if (paste.isPending) {
    if (password) {
      return (
        <Page width="tight">
          <UnlockForm onSubmit={setPassword} submitting />
        </Page>
      )
    }
    return (
      <Page>
        <Notice title="Loading paste…" busy />
      </Page>
    )
  }

  if (status === 401 || status === 403) {
    return (
      <Page width="tight">
        <UnlockForm
          onSubmit={setPassword}
          error={status === 403 ? "That password isn't right. Check it and try again." : undefined}
        />
      </Page>
    )
  }

  if (paste.isError) {
    const gone = status === 404 || status === 410
    return (
      <Page width="narrow">
        <Notice title={gone ? 'This paste is gone' : "Couldn't load this paste"} tone={gone ? 'neutral' : 'error'}>
          {gone
            ? 'It may have expired, or the link is wrong.'
            : problemMessage(paste.error, 'Check your connection and try again.')}
        </Notice>
        <LinkButton to="/" variant="primary">
          New paste
        </LinkButton>
      </Page>
    )
  }

  return <PasteView paste={paste.data} />
}

function fileTitle(file: PasteResponse['files'][number]): string {
  return file.title || `file-${file.sequence}${languageExtension(file.language)}`
}

function PasteView({ paste }: { paste: PasteResponse }) {
  const isPrivate = paste.visibility === 'PRIVATE'
  const now = useNow()
  const size = paste.files.reduce((total, file) => total + utf8Size(file.content), 0)
  const files = paste.files.map((file) => ({
    file,
    anchor: `file-${file.sequence}`,
    title: fileTitle(file),
  }))

  return (
    <Page>
      <title>{`${paste.name} · iris`}</title>
      <PasteHeader
        name={paste.name}
        fileCount={paste.files.length}
        visibility={paste.visibility}
        createdAt={paste.createdAt}
        expiresAt={paste.expiresAt}
        size={size}
        now={now}
        onDownload={() => downloadZip(`${paste.name}.zip`, paste.files)}
      />
      {files.length > 1 && (
        <FileNav
          files={files.map(({ file, anchor, title }) => ({ anchor, title, language: languageLabel(file.language) }))}
        />
      )}
      {files.map(({ file, anchor, title }) => (
        <FileSection
          key={file.sequence}
          anchor={anchor}
          title={title}
          language={file.language}
          content={file.content}
          rawHref={isPrivate ? undefined : `/api/pastes/${paste.id}/files/${file.sequence}/raw`}
        />
      ))}
    </Page>
  )
}
