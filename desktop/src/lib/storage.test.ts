import { expect, it } from 'vitest'
import { describePart, fileSize, isNearlyFull, usedSpace } from './storage'

it('writes sizes that are easy to read', () => {
  expect([0, 400, 1_000, 417_792, 999_600, 16_400_000, 1_550_000_000, 7e13].map(fileSize)).toEqual([
    'Nothing', 'Less than 1 KB', '1 KB', '418 KB', '1 MB', '16 MB', '1.6 GB', '70 TB',
  ])
})

it('says how long data is kept', () => {
  expect(describePart({ kind: 'ERRORS', bytes: 1, rows: 1, days: 30 }, 500).kept).toBe('The newest 500 copies of each error, for 30 days')
  expect(describePart({ kind: 'LOGS', bytes: 1, rows: 1, days: 7 }, 500).kept).toBe('7 days')
})

it('does not hide that something was not measured', () => {
  const part = { rows: null, days: null }
  expect(usedSpace([{ kind: 'ERRORS', bytes: 5, ...part }, { kind: 'LOGS', bytes: null, ...part }])).toEqual({ bytes: 5, complete: false })
  expect(usedSpace([{ kind: 'ERRORS', bytes: 5, ...part }, { kind: 'LOGS', bytes: 2, ...part }])).toEqual({ bytes: 7, complete: true })
})

it('warns before the disk is full', () => {
  expect(isNearlyFull({ freeBytes: 50e9, diskBytes: 100e9 })).toBe(false)
  expect(isNearlyFull({ freeBytes: 9e9, diskBytes: 100e9 })).toBe(true)
  expect(isNearlyFull({ freeBytes: 4e9, diskBytes: 20e9 })).toBe(true)
  expect(isNearlyFull({ freeBytes: null, diskBytes: null })).toBe(false)
})
