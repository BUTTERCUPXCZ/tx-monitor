# TX Monitor technical design

Version 3 in progress, 28 December 2026. Built: errors, performance, logs, metrics, dashboards,
alerts, uptime and AI monitoring. The final checks passed.

## Purpose and scope
Developers add OpenTelemetry to their apps. TX Monitor keeps the errors, groups repeats into issues
and shows them in a desktop app. The MVP covers React, Spring Boot and FastAPI on one machine.
Not in the MVP: accounts, source maps, email or Slack alerts, and stored traces, logs or metrics.
Version 3 adds stored traces, logs and metrics, dashboards and alerts; see their sections.

## Architecture
```text
React / Spring Boot / FastAPI --OTLP over HTTP + project key--> API --> Kafka --> Worker --> PostgreSQL
                                        traces, logs, metrics --> Kafka --> Worker --> ClickHouse
Desktop app <--HTTP + live updates + sign-in token-- API <-- Kafka (issues.changed)
```
The API and worker are one Java codebase and image, started with the Spring profile `api`,
`worker` or `telemetry`. Layers: controller, service, repository, model, dto, exception, messaging, config and
observability. ArchUnit checks the boundaries.

## How an error is processed
1. The API checks the `x-tx-monitor-key` header. Known keys are cached for 30 seconds, or for up to
   10 minutes while the database is down.
2. It reads OTLP protobuf or JSON, plain or gzip, up to 4 MB after decompression.
3. It keeps log records that hold an exception or have severity ERROR or higher, and exception events
   inside spans. Other logs are kept only if the project turned them on; spans also
   become performance data.
4. It applies the rate limit of 300 errors per minute per project.
5. The privacy filter builds the stored message from approved fields only.
6. Kafka confirms the message, then the API answers 200. If Kafka is down the answer is 503.
7. The worker saves the event. The Kafka offset is saved after the database transaction.

## Error ID
OpenTelemetry has no error ID. The API hashes project, trace ID, span ID, type and message, so the
same error sent as a log and as a span is stored once. Outside a trace, the time replaces the span.
The same error thrown twice within one span counts once.

## Kafka topics
| Topic | Purpose | Partitions | Kept for |
|---|---|---|---|
| `events.received` | Errors to process | 6 | 7 days |
| `events.retry` | Temporary failures, retried after 1 minute | 3 | 7 days |
| `events.failed` | Failed 5 times, or unreadable | 1 | 14 days |
| `issues.changed` | Issue and alert updates | 3 | 1 day |
| `telemetry.spans` | Performance data | 3 | 1 day, at most 256 MB each |
| `telemetry.logs` | Logs | 3 | 1 day, at most 256 MB each |
| `telemetry.metrics` | Measurements such as memory and CPU | 3 | 1 day, at most 256 MB each |

While the database is unreachable the worker waits instead of using up its attempts.

## Privacy
Approved attributes are listed in `PrivacyFilter`. Request bodies, headers, cookies, query values,
user IDs and unknown attributes are dropped before Kafka. `TextMasker` hides emails, tokens,
passwords, amounts, UUIDs and long numbers in messages and stack traces. Free text can still hold
private data that no pattern recognises.

Amounts are hidden when they have a currency, follow a word such as "total", or are 10,000 or more with
two decimals. A smaller bare number such as 8528.52 stays, because tariff codes look the same.

## Database
`projects`, `project_keys`, `events`, `issues`, `outbox`, `access_tokens`, `users` and
`sign_ins`, managed by Flyway. Events
are deleted after 30 days; issues and their counts stay.

Of each issue only the newest 500 events are kept (`TX_MONITOR_EVENTS_PER_ISSUE`), because one broken loop could
otherwise save gigabytes a day. The worker deletes the oldest one in the transaction that saves a new one, while
the issue is locked, so the limit also holds with several workers. `event_count` still counts all. An issue is no
longer found by an environment or release that only its deleted events had. The saved row also keeps a message that Kafka delivers
twice from counting twice: a limit below 400 can count some errors again after a crash.

`GET /storage` measures PostgreSQL, ClickHouse and Kafka. The size of one app is its share of the rows, so it
is an estimate. PostgreSQL reuses freed space for new rows, but rarely gives it back to the disk.

## Grouping and issues
The first matching rule makes the fingerprint: custom fingerprint; error type and the app's own stack
frames without line numbers; type and masked message; message. States are open, resolved and ignored.
A resolved issue reopens when the error returns.

## Linking frontend and backend
The browser sends `traceparent` to approved backends, and the backend error carries that trace ID.
Browsers do not connect a failed request with the error thrown after it, so `@tx-monitor/react`
remembers failed requests and gives the error their trace ID. The link is exact when the error is or
carries the request; otherwise the request must be the only one that failed in the last second, with no
click since. The browser also sends its page loads and requests as performance data, unless the app turns that off.

## Performance data

Apps send spans: timed steps such as a page load, a request or a database query. They take their own
way, so heavy traffic never delays errors:

1. The API saves the errors of a message first. Then it filters the spans and puts them into the
   Kafka topic `telemetry.spans`, which keeps one day and at most 256 MB for each of 3 partitions.
2. The telemetry worker has its own consumer group and moves them to ClickHouse in batches. While
   ClickHouse is down they wait in Kafka. Errors, issues and the health checks do not use ClickHouse.
3. The API calculates the graphs from the spans when they are asked for. "Typical" is the median and
   "slow" the 95th percentile. A span that arrives twice counts once.

Kinds shown in graphs: `SERVER` (requests an app answers), `PAGE` (page loads, sent by our React
package) and `CLIENT` (requests an app sends). A request failed if its span has the status error or its
HTTP status is 500 or higher. Browser permission checks (`OPTIONS`) are left out.

Privacy: the same approved fields and masking as for errors. Values in SQL become `?`, and address
parts with digits become `[id]` in names too. Span events, links and all other attributes are dropped.

ClickHouse may use 1.5 GB of memory; `clickhouse/` holds the settings that keep it small. They are
built into its image and not mounted: Docker starts before an extra disk is mounted, would create
empty folders in its place, and the disk would then get another name. Its tables are created on first use. Daily limits are counted in the API process and start again with it.

## Logs

Logs go the same way as performance data, through their own topic and consumer group, and only for
projects where "Save logs" is on. It is off for every new project, because logs are the most likely
place for private text. The masking and approved fields are those of errors; names cannot be recognised.
Turning it off counts at once, and saved logs stay until their 7 days are over.

Errors are found before this choice, so issues work without saved logs. A log carries the trace ID of
its request, which is how an error or a request shows its logs. React apps send only errors.

## Metrics and dashboards

Apps send measurements to `POST /v1/metrics`, by default once a minute. For Live graphs
our setup steps send them every 2 seconds, and 10 seconds is enough once deployed. The API adds the values of all
attributes together and drops the attributes, so they cannot carry private values. Of the running copy
of an app, only a fingerprint is kept. Left out: `http.*`, because requests are counted from traces;
`system.*`, because it is about the whole computer; and what OpenTelemetry measures about itself.

| Kind | Example | Graph |
|---|---|---|
| `LEVEL` | Memory in use | Mean of the copies of the app |
| `COUNTER` | Orders created | Growth per minute. A restart starts again at zero |
| `AVERAGE` | Length of a pause | Sum divided by count |

Rows are kept for 30 days in the ClickHouse table `metrics`. A repeated measurement replaces itself.
Every app has a ready-made dashboard, which the desktop app builds from the platform. Own dashboards
are in PostgreSQL and can mix graphs of several apps.

**Live** shows the last 2 minutes in steps of 2 seconds and asks the API every 2 seconds, on dashboards
and on the page of one app. A level is held for up to 14 seconds until its next measurement; a longer
silence stays a gap. Requests are counted per step, because a rate over 2 seconds would mislead.

The bell in the title bar counts and lists what needs a person now, on every page. The desktop app works it out
from answers that the API already gives (`desktop/src/lib/attention.ts`):

- alerts that are active now, and uptime checks that are down;
- apps where at least 5% of 20 or more requests failed in the last hour, unless an alert says so already;
- apps that measure themselves but sent nothing for 3 minutes;
- open issues, the newest ten with their cause.

If one of these answers is missing, the list says that it could not check everything, never that all is well.

## Alerts

Rules are in PostgreSQL. Every 30 seconds the telemetry worker compares the last 5 minutes of each
app with its limits:

- `SLOW`: the time that 95 of 100 requests stay under. For React apps, page loads.
- `FAILING`: the share of failed requests. For React apps, the requests they send.

Fewer than 5 requests never start an alert, and end an open one. A rule has at most one open alert
(unique index), so two workers do not notify twice. Start and end are written to the outbox in the
same transaction and reach the desktop app the same way as issues. The desktop app always shows them,
unless notifications are off. While ClickHouse is stopped nothing is checked, and open alerts stay open.

## Performance and trace screens

The layout follows SigNoz with the TX Navigator colours. Database calls are
`CLIENT` spans with a `db.system.name`; every other `CLIENT` span is a call to another service.

The performance page starts with a list of all apps, like the services page of SigNoz: one row per
project, measured by the requests it answered, or by page loads for a React app. A row opens the graphs.

Apdex is (good + acceptable / 2) / all. Good is up to 500 ms, or 2 seconds for page loads; acceptable
is up to four times that; a failure counts as 0.

The trace search lists the first step of each request. A request that starts in an app without TX
Monitor has no first step here, so it is found only after choosing one of the apps it reached. It
offers up to 10,000 results.

## Admin account

There is one account, with the role `ADMIN`; the `role` column is there for more roles later. The access
token from `.env` creates it and resets a forgotten password, and signs nobody in once the account exists.

Passwords have 12 characters or more and are kept as BCrypt hashes, sign-in tokens as SHA-256 hashes. Five wrong
passwords block the account for 15 minutes; each attempt is counted before the password is compared, so
many at once do not help. A sign-in lasts 30 days. A new password ends all other sign-ins, but an open live
connection stays until it closes. Only the sign-in, setup and reset addresses, health and ingest are open;
`AccountFlowTest` calls every other address without a sign-in and expects a refusal.

## Uptime

The worker asks each address for an answer every minute (`TX_MONITOR_UPTIME_INTERVAL`), waits at most
10 seconds, and never reads the content. A status below 400 is up; redirects are not followed. It does
not use ClickHouse, so it also works while that is stopped. Results are in PostgreSQL for 30 days.
Due checks are taken with `FOR UPDATE SKIP LOCKED`, so two workers do not check twice, and times missed
while the computer slept are not made up for.

Every check has its own `DOWN` alert, which starts after 2 failures in a row. The limit can be changed;
the alert is deleted only with its check.

## AI monitoring

A span with a model name in `gen_ai.request.model` or `gen_ai.response.model` is stored with the kind
`AI`, and the model as its endpoint. Kept are the model, provider, operation and token counts. Prompts
and answers are not on the list of approved fields, the span name is built from operation and model,
and logs with a `gen_ai.` event name are dropped, even when a project saves its logs. An error message
of an AI library is treated like any other error message: it is masked, but could quote a prompt.
Agent spans around the calls are not counted. If two libraries both measure the same call, it counts
twice.

## Final checks

28 December 2026, on one laptop, with 512 MB for each Java program. For 75 seconds, about
57 errors, 2,100 spans, 570 logs and 140 measurements were confirmed each second, while the worker,
API, Kafka, PostgreSQL and ClickHouse were killed and started again, one after the other.

| Check | Result |
|---|---|
| Confirmed errors that were lost | 0 of 4,240; none was saved twice |
| Confirmed spans that were lost | 0 of 159,000 |
| Planted email, password, card, token and amount | Found in no Kafka topic, table or program log |
| Most memory | API 404 MB, worker 383 MB, Kafka 488 MB, ClickHouse 110 MB, PostgreSQL 72 MB |
| Time to confirm an error | Half within 11 ms; during crashes up to a few seconds |

The checks led to fixes: large amounts without a currency are masked, a crashed worker is replaced after
15 instead of 45 seconds, native memory is limited, and an outage no longer logs a line per message.
Not checked: a power failure, where Kafka can lose what the disk had not written yet.

## Connecting an app

`GET /connect.sh` and `GET /connect/tx-monitor-react.tgz` need no sign-in, because they hold nothing private; the
project key is part of the command that the desktop app shows. The script checks the key and the server first,
compares the Java agent with a fixed SHA-256, and writes `tx-monitor.env` or `src/monitoring.ts`. Gradle gets the
agent through an init script and Maven through a property, so no build file changes.

The API notes in memory what each project sends and saves it to `project_signals` every 2 seconds, so apps never
wait for that. A project is **Connected** when something arrived in the last 3 minutes. Without that, an app that
measures itself has **No data**; a React app only has **No recent data**, because it sends nothing while unused.

## Load test

28 December 2026, with k6 on the same laptop and the memory limits of `docker-compose.yml`, 8 seconds for each
step and without the limit of 300 errors a minute.

| Load | Result |
|---|---|
| Errors, spans and logs, 4,000 requests a second | None failed; 99% answered within 219 ms |
| The same, 6,000 a second | None failed, but only about 4,800 were answered each second |
| The same five screens, 400 a second | None failed; 99% within 192 ms |
| Screens that mostly differ, 100 a second | None failed; 99% within 420 ms |
| 1,000 from apps and 400 screens a second together | None failed; 99% within 210 and 554 ms |

Every accepted error, span and log was saved, and no error twice. Equal ClickHouse queries that run at the
same moment share one answer. Of the others 12 run at once and about 60 wait, for up to 3 seconds; more are refused
with 503, so that screens never take the threads that incoming errors need.

## Desktop app
Tauri and React with the TX Navigator theme and components. The sign-in token stays in the system
keychain. The React side passes it on once, when it is entered, and cannot read it back.

## Limits
One Kafka broker, one account, localhost only. Before deployed apps send data: HTTPS, source
maps, backups, and three brokers or managed Kafka. OpenTelemetry's browser packages are experimental,
so versions are pinned.
