import { expect, it } from 'vitest'
import { cleanToken } from './token'

it.each(['txt_1', ' txt_1\n', 'TXM_ACCESS_TOKEN=txt_1', 'export TXM_ACCESS_TOKEN = "txt_1"'])('reads %s', (text) => {
  expect(cleanToken(text)).toBe('txt_1')
})
