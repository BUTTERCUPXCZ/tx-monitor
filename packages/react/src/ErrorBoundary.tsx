'use client'
import { Component, type ErrorInfo, type ReactNode } from 'react'
import { componentNames } from './component-names.ts'
import { captureReactError } from './monitor.ts'

interface Props {
  children: ReactNode
  /** Shown instead of the broken part. Call retry to show the children again. */
  fallback: ReactNode | ((retry: () => void) => ReactNode)
}

interface State {
  failed: boolean
}

/** Keeps one broken part from emptying the whole page, and reports its error. */
export class ErrorBoundary extends Component<Props, State> {
  override state: State = { failed: false }

  static getDerivedStateFromError(): State {
    return { failed: true }
  }

  override componentDidCatch(error: unknown, info: ErrorInfo): void {
    captureReactError(error, componentNames(info.componentStack))
  }

  readonly #retry = () => this.setState({ failed: false })

  override render(): ReactNode {
    const { children, fallback } = this.props
    if (!this.state.failed) return children
    return typeof fallback === 'function' ? fallback(this.#retry) : fallback
  }
}
