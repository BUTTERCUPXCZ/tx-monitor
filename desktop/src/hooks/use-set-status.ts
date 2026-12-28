import { useMutation, useQueryClient } from '@tanstack/react-query'
import { api } from '@/lib/api'
import type { IssueStatus } from '@/lib/types'

export interface StatusChange {
  ids: number[]
  status: IssueStatus
}

export function useSetStatus() {
  const client = useQueryClient()
  return useMutation({
    mutationFn: ({ ids, status }: StatusChange) => api.setStatus(ids, status),
    onSuccess: () => client.invalidateQueries(),
  })
}
