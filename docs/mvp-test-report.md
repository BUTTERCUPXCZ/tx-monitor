# TX Monitor MVP: test report

28 December 2026. Tested on one laptop with a separate installation of `docker-compose.yml` that had its
own database, ports and keys. "Lost" means: the server confirmed an error, but it is not in the database.

## Results

| Check | Result |
|---|---|
| First start from nothing | Works in 13 seconds with downloads and build steps cached; a new machine takes longer |
| 20,000 errors at once | About 2,100 a second received; all saved once, 0 lost, saved within 9 more seconds |
| Worker killed during traffic | 0 lost; catches up in about 45 seconds |
| Kafka killed during traffic | 0 lost; apps get "try again" until it is back |
| Database stopped for 8 seconds | 0 lost; errors wait in Kafka |
| Everything killed at once (power cut) | 0 lost; ready after 30 seconds, waiting errors saved after 30 more |
| Message the database refuses | Does not block others; tried 5 times, then kept in the failed list and counted |
| Message that fails at first | Saved by a later attempt |
| Same error sent three times | Saved once |
| Limit per project | 300 errors a minute accepted, the rest refused |
| Private data | 13 invented values (email, card, phone, amount, password, tokens, chat, form, user, cookie, query, ID): none found in PostgreSQL, Kafka or the server logs |
| React error linked to its backend error | Works for Spring Boot and FastAPI |
| Apps while TX Monitor is down | Sample apps answer normally; errors arrive again after it is back |
| Memory | API 375 MB, worker 360 MB, PostgreSQL 132 MB, Kafka 452 MB at the busiest measurement |

Automatic tests: 65 server, 23 desktop, 15 React package, 7 native. The keychain test runs separately and last passed in step 3.

## Found and fixed

`docker compose up --build` could fail on a machine without the image, because the API and the worker
built the same image at the same time. Only the API builds it now.

## Known limits

- Names and other free text inside an error message cannot be recognised as private. Only known patterns
  and fields are removed.
- An app that is refused or cannot reach TX Monitor gives up after some tries. Those errors are lost.
- After 300 errors a minute, a project's further errors are not saved in that minute.
- Minified React code shows short names until source maps are added.
- Everything runs on one machine, without accounts or HTTPS. Do not send data from deployed apps yet.

## Not tested

- A real restart of the laptop (the power cut was simulated by killing all containers).
- The package inside a TradeXpress app.
- Running for days, other browsers than Chromium, and other systems than Ubuntu.
