import { expect, it } from 'vitest'
import { isPasswordReady, isSignedOut, looksLikeEmail, passwordProblem } from './account'
import { ApiError } from './native'

it('checks a new password', () => {
  const good = 'correct horse battery'
  expect(passwordProblem('', '')).toBeNull()
  expect(passwordProblem('short', '')).toContain('at least 12')
  expect(passwordProblem('é'.repeat(40), '')).toContain('too long')
  expect(passwordProblem(good, 'other')).toContain('not the same')
  expect([isPasswordReady(good, good), isPasswordReady(good, ''), isPasswordReady('short', 'short')]).toEqual([true, false, false])
})

it('recognises an email', () => {
  expect([' a@b.example ', 'a@b', 'a', 'a b@c', '@b'].map(looksLikeEmail)).toEqual([true, true, false, false, false])
})

it('knows when a sign-in ended', () => {
  expect([new ApiError(401, ''), new ApiError(0, ''), new Error('x')].map(isSignedOut)).toEqual([true, false, false])
})
