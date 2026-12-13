type Problem = {
  status?: number
  title?: string
  detail?: string
}

function asProblem(error: unknown): Problem | undefined {
  return typeof error === 'object' && error !== null ? (error as Problem) : undefined
}

export function problemStatus(error: unknown): number | undefined {
  return asProblem(error)?.status
}

export function problemMessage(error: unknown, fallback: string): string {
  return asProblem(error)?.detail || fallback
}
