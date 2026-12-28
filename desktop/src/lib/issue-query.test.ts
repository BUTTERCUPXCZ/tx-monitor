import { describe, expect, it } from 'vitest'
import { DEFAULT_FILTERS, isNarrowed, toQuery } from './issue-query'

describe('toQuery', () => {
  it('leaves out empty filters', () => {
    expect(toQuery(DEFAULT_FILTERS)).toBe('status=OPEN&sort=LAST_SEEN&page=0&size=25')
  })

  it('escapes text and leaves out the status for all issues', () => {
    const query = toQuery({ ...DEFAULT_FILTERS, status: 'ALL', search: ' a&b=/% ', page: 2 })
    expect(query).toBe('q=a%26b%3D%2F%25&sort=LAST_SEEN&page=2&size=25')
  })
})

describe('isNarrowed', () => {
  it('ignores the status, the order and spaces', () => {
    expect(isNarrowed({ ...DEFAULT_FILTERS, status: 'IGNORED', sort: 'EVENTS', search: ' ' })).toBe(false)
    expect(isNarrowed({ ...DEFAULT_FILTERS, side: 'BACKEND' })).toBe(true)
  })
})
