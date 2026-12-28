import { useQuery } from '@tanstack/react-query'
import { api } from '@/lib/api'
import { findConcerns, healthOf } from '@/lib/attention'
import { DEFAULT_FILTERS } from '@/lib/issue-query'
import { RELOAD_MS } from '@/lib/reload'
import { useNow } from './use-now'

/** What needs a person now, and how each app is doing. Every place that asks shares the same answers. */
export function useAttention() {
  const now = useNow(RELOAD_MS)
  const projects = useQuery({ queryKey: ['projects'], queryFn: api.projects, refetchInterval: RELOAD_MS })
  const issues = useQuery({ queryKey: ['issues', DEFAULT_FILTERS], queryFn: () => api.issues(DEFAULT_FILTERS) })
  const rules = useQuery({ queryKey: ['alert-rules'], queryFn: api.alertRules })
  const uptime = useQuery({ queryKey: ['uptime', 'HOUR'], queryFn: () => api.uptime('HOUR'), refetchInterval: RELOAD_MS })
  const apps = useQuery({ queryKey: ['performance', 'apps', 'HOUR'], queryFn: () => api.apps('HOUR'), refetchInterval: RELOAD_MS })

  const all = [projects, issues, rules, uptime, apps]
  const failed = all.filter((query) => query.error)
  const concerns = findConcerns({ projects: projects.data ?? [], rules: rules.data ?? [], uptime: uptime.data ?? [], apps: apps.data ?? [] }, now)
  const totalIssues = issues.data?.total ?? 0
  return {
    concerns,
    issues: issues.data?.items ?? [],
    totalIssues,
    count: concerns.length + totalIssues,
    /** Undefined until the projects are known. */
    apps: projects.data?.map((project) => ({ project, health: healthOf(project, concerns, now) })),
    checking: all.some((query) => query.isPending),
    /** Without every answer, "nothing needs you" could be wrong. */
    error: failed[0]?.error ?? null,
    retry: () => void Promise.all(failed.map((query) => query.refetch())),
  }
}
