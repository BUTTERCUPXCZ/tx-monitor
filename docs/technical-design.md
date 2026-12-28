# TX Monitor technical design (MVP)

Version 2.1, 28 December 2026. Step 1 is built; sections marked *planned* are not.

## Purpose and scope
Developers add OpenTelemetry to their apps. TX Monitor keeps the errors, groups repeats into issues
and shows them in a desktop app. The MVP covers React, Spring Boot and FastAPI on one machine.
Not in the MVP: accounts, source maps, email or Slack alerts, and stored traces, logs or metrics.

## Architecture
```text
React / Spring Boot / FastAPI --OTLP over HTTP + project key--> API --> Kafka --> Worker --> PostgreSQL
Desktop app (planned) <--HTTP + live updates + access token-- API <-- Kafka (issues.changed, planned)
```
The API and worker are one Java codebase and image, started with the Spring profile `api` or
`worker`. Layers: controller, service, repository, model, dto, exception, messaging, config and
observability. ArchUnit checks the boundaries.

## How an error is processed
1. The API checks the `x-tx-monitor-key` header. Known keys are cached for 30 seconds, or for up to
   10 minutes while the database is down.
2. It reads OTLP protobuf or JSON, plain or gzip, up to 4 MB after decompression.
3. It keeps log records that hold an exception or have severity ERROR or higher, and exception events
   inside spans. Everything else is dropped.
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
| `issues.changed` (planned) | Issue updates | 3 | 1 day |

While the database is unreachable the worker waits instead of using up its attempts.

## Privacy
Approved attributes are listed in `PrivacyFilter`. Request bodies, headers, cookies, query values,
user IDs and unknown attributes are dropped before Kafka. `TextMasker` hides emails, tokens,
passwords, amounts, UUIDs and long numbers in messages and stack traces. Free text can still hold
private data that no pattern recognises.

## Database
`projects`, `project_keys`, `events`, `issues`, `outbox` and `access_tokens`, managed by Flyway. Events
are deleted after 30 days; issues and their counts stay.

## Grouping and issues
The first matching rule makes the fingerprint: custom fingerprint; error type and the app's own stack
frames without line numbers; type and masked message; message. States are open, resolved and ignored.
A resolved issue reopens when the error returns.

## Linking frontend and backend
The browser sends `traceparent` to approved backends, and the backend error carries that trace ID.
Browsers do not connect a failed request with the error thrown after it, so `@tx-monitor/react`
remembers failed requests and gives the error their trace ID. The link is exact when the error is or
carries the request; otherwise the request must be the only one that failed in the last second, with no
click since. The browser sends errors only, no traces.

## Desktop app
Tauri and React with the TX Navigator theme and components. The access token stays in the system
keychain. The React side passes it on once, when it is entered, and cannot read it back.

## Limits
One Kafka broker, no accounts, localhost only. Before deployed apps send data: HTTPS, accounts, source
maps, backups, and three brokers or managed Kafka. OpenTelemetry's browser packages are experimental,
so versions are pinned.
