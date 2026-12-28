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
export const saveToken = (token: string) => call<null>('save_token', { token })
export const forgetToken = () => call<null>('forget_token')
export const getSettings = () => call<Settings>('get_settings')
export const saveSettings = (settings: Settings) => call<Settings>('save_settings', { settings })
