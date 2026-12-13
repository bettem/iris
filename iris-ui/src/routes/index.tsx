import { useMutation } from '@tanstack/react-query'
import { createFileRoute, useNavigate } from '@tanstack/react-router'
import { createPasteMutation } from '@/client/@tanstack/react-query.gen'
import { NewPasteForm, toCreatePasteRequest, type NewPasteValues } from '@/components/NewPasteForm'
import { Page } from '@/components/Page'
import { PageTitle } from '@/components/PageTitle'
import { languageLabel } from '@/lib/languages'
import { problemMessage } from '@/lib/problem'

export const Route = createFileRoute('/')({
  head: () => ({ meta: [{ title: 'New paste · iris' }] }),
  component: NewPastePage,
})

function NewPastePage() {
  const navigate = useNavigate()
  const create = useMutation(createPasteMutation())

  const submit = async (values: NewPasteValues) => {
    const body = toCreatePasteRequest(values)
    const paste = await create.mutateAsync({ body }).catch(() => undefined)
    if (!paste) return
    await navigate({
      to: '/pastes/$id/created',
      params: { id: paste.id },
      state: {
        created: {
          id: paste.id,
          name: paste.name,
          visibility: body.visibility,
          expiresAt: paste.expiresAt,
          languages: values.files.map((file) => languageLabel(file.language)),
        },
      },
    })
  }

  return (
    <Page>
      <PageTitle>New paste</PageTitle>
      <NewPasteForm
        onSubmit={submit}
        error={create.isError ? problemMessage(create.error, "The paste couldn't be created. Try again.") : undefined}
      />
    </Page>
  )
}
