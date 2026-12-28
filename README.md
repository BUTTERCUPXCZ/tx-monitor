# TX Monitor

Collects errors from frontend and backend apps through OpenTelemetry. Local MVP: errors
are received, filtered, saved and grouped into issues, which the desktop app shows. React apps connect
with [our package](packages/react/README.md), which links their errors to the backend error behind them.
See [the technical design](docs/technical-design.md) and [the test report](docs/mvp-test-report.md).

## Start

```bash
scripts/setup-dev.sh                # once, and after updates: creates or completes .env
docker compose up -d --build --wait # Kafka, PostgreSQL, API and worker
```

Or run the Java parts directly in your terminal, without building the image:

```bash
docker compose up -d --wait postgres kafka
scripts/run-server.sh api      # first terminal
scripts/run-server.sh worker   # second terminal
```

Then start the sample apps, each in its own terminal:

```bash
examples/spring-boot/run.sh                          # http://localhost:8181/quote and /logged
examples/fastapi/run.sh                              # http://localhost:8182/duty and /logged
(cd packages/react && pnpm install && pnpm build)    # once, and after changes to the package
cd examples/react && pnpm install && pnpm dev        # http://localhost:5180
```

Open http://localhost:5180, press the buttons, wait about five seconds, then run
`scripts/issues.sh` for the issues, or `scripts/recent-errors.sh` for the single errors.

| Port (localhost only) | Service |
|---|---|
| 8090 | API: `/v1/logs`, `/v1/traces`, `/health/live`, `/health/ready` |
| 5433 | PostgreSQL |
| 9094 | Kafka |

## Desktop app

```bash
cd desktop
pnpm install
pnpm tauri build --no-bundle                    # once, and after changes
src-tauri/target/release/tx-monitor-desktop     # start
```

On the first start, paste the line `TXM_ACCESS_TOKEN=…` from `.env`. The app keeps
it in the system keychain. Closing the window keeps the app in the tray; quit from the tray menu.
While changing the app, use `pnpm tauri dev` instead.

The theme and shared components are copies from TX Navigator (table: TX Academe, tabs: TX LogiNet).
Later theme changes there must be copied across.

## Desktop API

Every `/api/v1` address needs the header `Authorization: Bearer <TXM_ACCESS_TOKEN from .env>`.

| Address | Purpose |
|---|---|
| `GET /issues` | List; filters `projectId`, `status`, `level`, `side`, `environment`, `release`, `q`; also `sort`, `page`, `size` |
| `PATCH /issues` | Mark as fixed, ignore or reopen: `{"ids":[1],"status":"RESOLVED"}` |
| `GET /issues/{id}`, `GET /issues/{id}/events` | One issue and its errors |
| `GET /events/{id}`, `GET /events/{id}/related` | One error with its stack trace, and errors of the same trace |
| `GET /filters`, `GET /status` | Filter values; number of messages that could not be saved |
| `GET /stream` | Live updates (Server-Sent Events) |
| `GET/POST /projects`, `PATCH/DELETE /projects/{id}` | Projects. Deleting one **also deletes its issues and errors** |
| `POST /projects/{id}/keys`, `PATCH /keys/{id}` | Add a key; turn a key on or off |

Errors are deleted after 30 days (`TX_MONITOR_RETENTION_DAYS`). Issues and their counts stay.

## Check

```bash
cd server && ./gradlew check   # formatting, architecture rules and tests; needs Docker
cd packages/react && pnpm typecheck && pnpm lint && pnpm test   # React package
scripts/check-file-size.sh     # 300-line limit, from the repository root
cd desktop && pnpm lint && pnpm test && pnpm build   # desktop screens
cd desktop/src-tauri && cargo test                   # desktop native side
```

## Stop and roll back

`docker compose down` stops everything and keeps the data. `docker compose down -v` also **deletes
all saved errors**.

## Connect a FastAPI app: known behaviour

FastAPI's CORS middleware does not add its headers to unhandled 500 errors. The browser then reports
"Failed to fetch" instead of status 500. Both errors are still captured and linked.
