const MAX_COMPONENTS = 8

/**
 * Shortens React's component stack to names, outermost first: "App › OrderPage › Total".
 * Names of one or two letters come from a minified build and say nothing, so they are left out.
 */
export function componentNames(componentStack: string | null | undefined): string {
  const names = [...(componentStack ?? '').matchAll(/^\s*(?:at )?([A-Z][\w$.]{2,})/gm)].map((match) => match[1])
  return names.filter((name) => name !== 'ErrorBoundary').slice(0, MAX_COMPONENTS).reverse().join(' › ')
}
