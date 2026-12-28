import { expect, it } from 'vitest'
import { componentNames } from '../src/component-names.ts'
import { addressPattern, safePath, safeUrl } from '../src/privacy.ts'
import { Steps } from '../src/steps.ts'

it('keeps only a safe path of an address', () => {
  expect(safePath('/users/42/edit?email=a@b.ph#x', 'http://localhost')).toBe('/users/[id]/edit')
  expect(safePath('/api/v1/orders/A7', 'http://localhost')).toBe('/api/v1/orders/[id]')
  expect(safeUrl('http://a.ph/v2/7?q=1', 'http://localhost')).toBe('http://a.ph/v2/[id]')
  expect(safePath('http://', 'http://localhost')).toBe('[unknown address]')
})

it('keeps the last 20 steps, each on one short line', () => {
  const steps = new Steps()
  for (let i = 0; i < 25; i++) steps.add('click', `button\n${'x'.repeat(200)}`)
  expect(steps.list()).toHaveLength(20)
  expect(steps.list()[0]).toMatch(/^\S+ click button x+$/)
  expect(steps.list()[0]!.length).toBeLessThan(160)
})

it('shortens the component stack of Chrome and Firefox', () => {
  expect(componentNames('\n    at Total (http://localhost/src/a.tsx:1:2)\n    at div (<anonymous>)\n    at ErrorBoundary (x)\n    at App (y)')).toBe('App › Total')
  expect(componentNames('Total@http://localhost/a.tsx:1:2\ndiv@\nApp@http://localhost/b.tsx:3:4')).toBe('App › Total')
  expect(componentNames(undefined)).toBe('')
})

it('matches a backend and everything under it only', () => {
  const pattern = addressPattern('http://localhost:8181/')
  expect(pattern.test('http://localhost:8181/quote?a=1')).toBe(true)
  expect(pattern.test('http://localhost:8181')).toBe(true)
  expect(pattern.test('http://localhost:81810/quote')).toBe(false)
  expect(addressPattern('https://api.example.com').test('https://api.example.com.evil.ph/')).toBe(false)
})
