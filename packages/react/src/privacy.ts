/**
 * Path parts with digits are often IDs, so they are hidden before anything leaves the browser.
 * Versions such as "v1" stay.
 */
export function safePath(url: string, base: string): string {
  try {
    return new URL(url, base).pathname.replace(/(?<=\/)(?!v\d{1,2}(?:\/|$))[^/]*\d[^/]*/g, '[id]')
  } catch {
    return '[unknown address]'
  }
}

/** The same for a whole address, without its query. */
export function safeUrl(url: string, base: string): string {
  try {
    return new URL(url, base).origin + safePath(url, base)
  } catch {
    return '[unknown address]'
  }
}

/** Matches an address and everything under it, but not a longer host or port. */
export const addressPattern = (address: string) =>
  new RegExp(`^${address.replace(/\/+$/, '').replace(/[.*+?^${}()|[\]\\]/g, '\\$&')}(?:[/?#]|$)`)

export const matches = (text: string, patterns: (string | RegExp)[]) =>
  patterns.some((pattern) => (typeof pattern === 'string' ? text.includes(pattern) : text.search(pattern) >= 0))
