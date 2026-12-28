/** Path parts with digits are often IDs, so they are hidden before anything leaves the browser. */
export function safePath(url: string, base: string): string {
  try {
    return new URL(url, base).pathname.replace(/[^/]*\d[^/]*/g, '[id]')
  } catch {
    return '[unknown address]'
  }
}

/** Matches an address and everything under it, but not a longer host or port. */
export const addressPattern = (address: string) =>
  new RegExp(`^${address.replace(/\/+$/, '').replace(/[.*+?^${}()|[\]\\]/g, '\\$&')}(?:[/?#]|$)`)

export const matches = (text: string, patterns: (string | RegExp)[]) =>
  patterns.some((pattern) => (typeof pattern === 'string' ? text.includes(pattern) : text.search(pattern) >= 0))
