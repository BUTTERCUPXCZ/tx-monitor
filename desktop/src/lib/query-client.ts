import { QueryCache, QueryClient } from '@tanstack/react-query'
import { isSignedOut } from './account'
import { ApiError } from './native'

/** Our server runs on this computer, so requests must also work without an internet connection. */
export const queryClient: QueryClient = new QueryClient({
  queryCache: new QueryCache({
    // A sign-in can end while a page is open. The account is then asked again, which shows the sign-in page.
    onError: (error, query) => {
      if (isSignedOut(error) && query.queryKey[0] !== 'account') void queryClient.invalidateQueries({ queryKey: ['account'] })
    },
  }),
  defaultOptions: {
    queries: {
      networkMode: 'always',
      staleTime: 5_000,
      retry: (failures, error) => failures < 1 && error instanceof ApiError && error.status === 0,
    },
    mutations: { networkMode: 'always' },
  },
})
