export interface MonitorOptions {
  /** Address of the TX Monitor server, for example http://localhost:8090. */
  server: string
  /** The project key. It can only send errors, so it may be in the page. */
  projectKey: string
  /** Name of this app. */
  app: string
  /** Version of this app, to see which release an error came from. */
  version?: string
  /** For example local, staging or production. */
  environment?: string
  /**
   * Backends on another address, for example http://localhost:8080, whose errors should be linked to the errors of this page.
   * Each one must allow the request header "traceparent" in its CORS settings; otherwise the
   * browser blocks the requests to it. Backends on the same address as the page need no entry.
   */
  backends?: (string | RegExp)[]
  /** Also measure page loads and requests for the performance graphs. Default: true. */
  performance?: boolean
  privacy?: PrivacyOptions
}

export interface PrivacyOptions {
  /** Record the last clicks, pages and requests before an error. Default: true. */
  recordSteps?: boolean
  /** Also record the text of clicked buttons and links. Default: false, because it can hold private data. */
  recordClickText?: boolean
  /** Errors whose message contains one of these are never sent. */
  ignoreErrors?: (string | RegExp)[]
  /** Last chance to change an error, or to return null to not send it. */
  beforeSend?: (error: OutgoingError) => OutgoingError | null
}

export interface OutgoingError {
  type?: string
  message: string
  stacktrace?: string
  /** Page address without its query. */
  page: string
  /** The last things that happened before the error, oldest first. */
  steps: string[]
}
