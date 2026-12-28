import { QueryClient } from '@tanstack/react-query'
import { ApiError } from './native'

/** Our server runs on this computer, so requests must also work without an internet connection. */
export const queryClient = new QueryClient({
  defaultOptions: {
    queries: {
      networkMode: 'always',
      staleTime: 5_000,
      retry: (failures, error) => failures < 1 && error instanceof ApiError && error.status === 0,
    },
    mutations: { networkMode: 'always' },
  },
})
