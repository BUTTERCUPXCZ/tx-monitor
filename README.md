# TX Monitor

Collects errors and performance data from frontend and backend apps through OpenTelemetry. The desktop
app groups errors into issues, shows graphs of how fast, busy and healthy each app is, searches
their logs, follows calls of AI models, and notifies you when an app is slow, fails often or is down. React apps connect with [our package](packages/react/README.md), which links their errors to the backend error behind them.
See [the technical design](docs/technical-design.md) and [the test report](docs/mvp-test-report.md).

## Start

```bash
scripts/setup-dev.sh                # once, and after updates: creates or completes .env
docker compose up -d --build --wait # databases, Kafka, API and workers
```

Or run the Java parts directly in your terminal, without building the image:

```bash
docker compose up -d --wait postgres kafka clickhouse
scripts/run-server.sh api      # first terminal
scripts/run-server.sh worker   # second terminal: errors, performance data, logs, metrics and alerts
```

Then start the sample apps, each in its own terminal:

```bash
examples/spring-boot/run.sh                          # http://localhost:8181/quote, /slow and /logged
examples/fastapi/run.sh                              # http://localhost:8182/duty, /slow and /logged
(cd packages/react && pnpm install && pnpm build)    # once, and after changes to the package
cd examples/react && pnpm install && pnpm dev        # http://localhost:5180
```

Open http://localhost:5180, press the buttons, wait about five seconds, then run
`scripts/issues.sh` for the issues, or `scripts/recent-errors.sh` for the single errors.

| Port (localhost only) | Service |
|---|---|
| 8090 | API: `/v1/logs`, `/v1/traces`, `/v1/metrics`, `/health/live`, `/health/ready` |
| 5433 | PostgreSQL |
| 9094 | Kafka |
| 8123 | ClickHouse, for performance data, logs and metrics |

## Connect your own app

In the desktop app, create a project and open **Connect your app**. It shows one command to run in the folder of
your app, on Linux or macOS:

```bash
curl -fsSL http://localhost:8090/connect.sh | bash -s -- http://localhost:8090 fastapi txm_…
```

It lists what it will do and asks first, never changes your code, and can be run again. `--live` sends memory and
CPU every 2 instead of 10 seconds, and `--yes` answers every question with yes. Afterwards the project shows
**Connected**. The same steps are there to follow by hand.

After changes in `packages/react`, run `scripts/pack-react.sh`: the server hands out that package to React apps.

## Desktop app

```bash
cd desktop
pnpm install
pnpm tauri build --no-bundle                    # once, and after changes
src-tauri/target/release/tx-monitor-desktop     # start
```

On the first start, create the admin account. The app asks for the line `TXM_ACCESS_TOKEN=…` from `.env`
as proof that the server is yours, and for a forgotten password it does so again. The sign-in lasts 30 days and
is kept in the system keychain. Closing the window keeps the app in the tray; quit from the tray menu.
While changing the app, use `pnpm tauri dev` instead.

The theme and shared components are copies from TX Navigator (table: TX Academe, tabs: TX LogiNet).
Later theme changes there must be copied across.

## Desktop API

Every `/api/v1` address needs the header `Authorization: Bearer <token>`. `POST /account/sign-in` answers
with a token. Until the admin account exists, `TXM_ACCESS_TOKEN` from `.env` also works; afterwards it can only
reset the password.

| Address | Purpose |
|---|---|
| `GET/POST /account/setup` | Whether the admin account is missing, and creates it; needs no sign-in |
| `POST /account/sign-in`, `POST /account/reset-password` | Answer with a token; need no sign-in |
| `GET /account`, `POST /account/password`, `POST /account/sign-out` | Who is signed in, a new password, and the end of this sign-in |
| `GET /issues` | List; filters `projectId`, `status`, `level`, `side`, `environment`, `release`, `q`; also `sort`, `page`, `size` |
| `PATCH /issues` | Mark as fixed, ignore or reopen: `{"ids":[1],"status":"RESOLVED"}` |
| `GET /issues/{id}`, `GET /issues/{id}/events` | One issue and its errors |
| `GET /events/{id}`, `GET /events/{id}/related` | One error with its stack trace, and errors of the same trace |
| `GET /performance/apps?range=` | Every app with its slowest time, failures, requests per second and Apdex |
| `GET /performance?projectId=&kind=&range=` | Numbers for the graphs; `kind` is `PAGE`, `SERVER`, `CLIENT`, `DATABASE` or `EXTERNAL`, `range` is `LIVE` (2 minutes), `HOUR`, `DAY`, `WEEK` or `MONTH` |
| `GET /performance/requests` | The 50 slowest requests; filters `projectId`, `kind`, `from`, `to`, `endpoint`, `failedOnly` |
| `GET /traces?range=` | Searches requests, 50 at a time; filters `projectId`, `q`, `failedOnly`, `minMs`, `slowestFirst`, `offset` |
| `GET /traces/{traceId}` | Every step and error of one request |
| `GET /logs?range=` | 100 logs, newest first; filters `projectId`, `level`, `q`, `traceId`; `before` and `beforeId` of the last one load older logs |
| `GET /metrics/names?projectId=` | The metrics an app sent in the last 7 days |
| `GET /metrics?projectId=&metric=&range=` | One metric over time |
| `GET/POST /dashboards`, `PATCH/DELETE /dashboards/{id}` | Your own dashboards; `charts` holds up to 20 graphs |
| `GET/POST /alert-rules`, `PATCH/DELETE /alert-rules/{id}` | Limits; `kind` is `SLOW` (milliseconds) or `FAILING` (percent) |
| `GET /uptime?range=`, `POST /uptime`, `PATCH/DELETE /uptime/{id}` | Addresses that are checked every minute, with their history |
| `GET /ai?range=&projectId=` | Calls, tokens, times and failures of AI models; without `projectId` for all apps |
| `GET /alerts` | The newest 50 times that a limit was passed |
| `GET /filters`, `GET /status` | Filter values; number of messages that could not be saved |
| `GET /storage` | The size of each kind of data and each app, and the free space on the disk |
| `GET /stream` | Live updates (Server-Sent Events) |
| `PATCH /projects/{id}` with `"storeLogs":true` | Save the logs of this project |
| `GET/POST /projects`, `PATCH/DELETE /projects/{id}` | Projects; `arrivals` says when each kind of data last arrived. Deleting one **also deletes its issues, errors, alerts and measurements** |
| `POST /projects/{id}/keys`, `PATCH /keys/{id}` | Add a key; turn a key on or off |

Errors are deleted after 30 days (`TX_MONITOR_RETENTION_DAYS`), and only the newest 500 copies of each error are kept
(`TX_MONITOR_EVENTS_PER_ISSUE`). Issues and their counts stay. **Storage** in the desktop app shows what takes the space.
Performance data and logs are deleted after 7 days, metrics, uptime results and past alerts after 30 days. One project saves at most 2,000,000 steps
(`TX_MONITOR_TELEMETRY_SPANS_PER_DAY`), 1,000,000 logs (`TX_MONITOR_TELEMETRY_LOGS_PER_DAY`) and
3,000,000 measurements (`TX_MONITOR_TELEMETRY_METRICS_PER_DAY`) a day; the rest of that day is dropped, errors never are.

Logs are saved only for projects where this is turned on: Projects, Settings, Save logs.

These retention times are set when the tables are created. Changing
`TX_MONITOR_TELEMETRY_RETENTION_DAYS` or `TX_MONITOR_TELEMETRY_METRIC_RETENTION_DAYS` later has no effect on existing tables.

Uptime checks run in the worker. When it runs in Docker, `localhost` means the container itself, so apps
on this computer can only be checked when the worker runs directly: `scripts/run-server.sh worker`.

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
all saved errors, performance data, logs, metrics, dashboards and alerts**.

## Back up and restore

```bash
scripts/backup.sh /mnt/backup/tx-monitor      # accounts, projects, errors, dashboards, alerts and .env
scripts/restore.sh /mnt/backup/tx-monitor/tx-monitor-2026-12-29-030000
```

Use a folder on another disk. The newest 14 backups are kept. They contain passwords and keys, so keep them private.
Requests, logs and metrics are not included. For a backup every night at 3:00, run `crontab -e` and add this line
with your own folders:

```
0 3 * * * "/home/me/tx-monitor/scripts/backup.sh" /mnt/backup/tx-monitor >> "$HOME/tx-monitor-backup.log" 2>&1
```

On a new computer, copy the file `env` of the backup to `.env` **before the first start**, instead of running
`scripts/setup-dev.sh`. Then run `docker compose up -d --build --wait` and restore.

## Connect a FastAPI app: known behaviour

FastAPI's CORS middleware does not add its headers to unhandled 500 errors. The browser then reports
"Failed to fetch" instead of status 500. Both errors are still captured and linked.
