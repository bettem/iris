export type Language = {
  id: string
  label: string
  extension: string
}

export const PLAIN_TEXT = 'text'

export const LANGUAGES: readonly Language[] = [
  { id: PLAIN_TEXT, label: 'Plain text', extension: '.txt' },
  { id: 'bash', label: 'Bash', extension: '.sh' },
  { id: 'c', label: 'C', extension: '.c' },
  { id: 'cpp', label: 'C++', extension: '.cpp' },
  { id: 'csharp', label: 'C#', extension: '.cs' },
  { id: 'css', label: 'CSS', extension: '.css' },
  { id: 'go', label: 'Go', extension: '.go' },
  { id: 'html', label: 'HTML', extension: '.html' },
  { id: 'java', label: 'Java', extension: '.java' },
  { id: 'javascript', label: 'JavaScript', extension: '.js' },
  { id: 'json', label: 'JSON', extension: '.json' },
  { id: 'kotlin', label: 'Kotlin', extension: '.kt' },
  { id: 'markdown', label: 'Markdown', extension: '.md' },
  { id: 'php', label: 'PHP', extension: '.php' },
  { id: 'python', label: 'Python', extension: '.py' },
  { id: 'ruby', label: 'Ruby', extension: '.rb' },
  { id: 'rust', label: 'Rust', extension: '.rs' },
  { id: 'sql', label: 'SQL', extension: '.sql' },
  { id: 'swift', label: 'Swift', extension: '.swift' },
  { id: 'typescript', label: 'TypeScript', extension: '.ts' },
  { id: 'yaml', label: 'YAML', extension: '.yaml' },
]

const BY_ID = new Map(LANGUAGES.map((language) => [language.id, language]))

export function languageLabel(id?: string | null): string {
  if (!id) return 'Plain text'
  return BY_ID.get(id)?.label ?? id
}

export function languageExtension(id?: string | null): string {
  return (id && BY_ID.get(id)?.extension) || '.txt'
}
