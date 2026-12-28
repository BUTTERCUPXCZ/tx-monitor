import type { Range } from './performance'

/** What the AI page shows. Without a project, all apps count. */
export interface AiChoice {
  projectId: number | null
  range: Range
}

export const DEFAULT_AI: AiChoice = { projectId: null, range: 'DAY' }
