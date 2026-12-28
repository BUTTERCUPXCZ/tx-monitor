import { invoke } from '@tauri-apps/api/core'
import type { Connection, Settings } from './types'

/** A failed call. Status 0 means that the server gave no answer. */
export class ApiError extends Error {
  readonly status: number

  constructor(status: number, message: string) {
    super(message)
    this.name = 'ApiError'
    this.status = status
  }
}

/** The native side reports either { status, message } or a plain text. */
function toApiError(reason: unknown): ApiError {
  if (typeof reason === 'object' && reason !== null && 'message' in reason) {
    const status = 'status' in reason ? Number(reason.status) : 0
    return new ApiError(status, String(reason.message))
  }
  return new ApiError(0, String(reason))
}

async function call<T>(command: string, args?: Record<string, unknown>): Promise<T> {
  try {
    return await invoke<T>(command, args)
  } catch (reason) {
    throw toApiError(reason)
  }
}

export const request = <T>(method: 'GET' | 'POST' | 'PATCH' | 'DELETE', path: string, body?: unknown) =>
  call<T>('api_request', { method, path, body: body ?? null })

export const getConnection = () => call<Connection>('get_connection')
/** Signing in happens on the native side, which keeps the token away from this page. */
export const needsAdmin = () => call<boolean>('needs_admin')
/** Without an access token, the one that this computer already has is used. */
export const createAdmin = (accessToken: string | null, name: string, email: string, password: string) =>
  call<null>('create_admin', { accessToken, name, email, password })
export const signIn = (email: string, password: string) => call<null>('sign_in', { email, password })
export const resetPassword = (accessToken: string, email: string, password: string) =>
  call<null>('reset_password', { accessToken, email, password })
export const signOut = () => call<null>('sign_out')
export const getSettings = () => call<Settings>('get_settings')
export const saveSettings = (settings: Settings) => call<Settings>('save_settings', { settings })
