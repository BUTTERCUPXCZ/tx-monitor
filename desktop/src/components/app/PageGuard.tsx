import { Component, type ReactNode } from 'react'
import { ErrorNote } from './Notice'

const PROBLEM = new Error('This page could not be shown. If TX Monitor was just updated, restart its server too, then try again.')

/** Keeps the menu and the window buttons when a page fails. React offers this only as a class. */
export class PageGuard extends Component<{ children: ReactNode }, { failed: boolean }> {
  override state = { failed: false }

  static getDerivedStateFromError() {
    return { failed: true }
  }

  override render() {
    return this.state.failed ? <ErrorNote error={PROBLEM} onRetry={() => this.setState({ failed: false })} /> : this.props.children
  }
}
