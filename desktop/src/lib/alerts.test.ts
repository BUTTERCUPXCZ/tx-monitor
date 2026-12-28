import { expect, it } from 'vitest'
import { limitText, readLimit } from './alerts'

it('reads limits', () => {
  expect(readLimit('SLOW', ' 1.5 ')).toBe(1_500)
  expect(readLimit('SLOW', '0,5')).toBe(500)
  expect(readLimit('FAILING', '5')).toBe(5)
})

it.each(['', '0', '-1', 'abc', '1e3', '100'])('refuses the limit "%s"', (text) => expect(readLimit('FAILING', text)).toBeNull())

it('writes limits in words', () => {
  expect(limitText('SLOW', 1_500, 'FASTAPI')).toBe('Answers take longer than 1.5 s')
  expect(limitText('FAILING', 5, 'REACT')).toBe('More than 5% of requests fail')
})
