import { ApiError } from './native'

/** Who is signed in. While no account exists, only `needsAdmin` is set. */
export interface Account {
  needsAdmin: boolean
  name: string | null
  email: string | null
  role: string | null
}

export const SHORTEST_PASSWORD = 12

/** What is wrong with a new password, or null. An empty field is not complained about yet. */
export function passwordProblem(password: string, repeated: string): string | null {
  if (password && password.length < SHORTEST_PASSWORD) return `Use at least ${SHORTEST_PASSWORD} characters.`
  if (new TextEncoder().encode(password).length > 72) return 'This password is too long.'
  if (repeated && repeated !== password) return 'The two passwords are not the same.'
  return null
}

export const isPasswordReady = (password: string, repeated: string) =>
  password !== '' && repeated !== '' && passwordProblem(password, repeated) === null

export const looksLikeEmail = (text: string) => /^[^\s@]+@[^\s@]+$/.test(text.trim())

export const isSignedOut = (error: unknown) => error instanceof ApiError && error.status === 401
