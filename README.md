# Toucan Bot

Toucan Bot is a Java-based Discord moderation project with three pieces: a JDA bot, a Spring Boot REST backend, and a React dashboard. The bot talks to Discord; the backend persists state (warnings, eventually more) in SQLite and exposes REST endpoints; the dashboard reads from the backend.

## What is in this repo

The repository is a multi-module Maven project plus a standalone frontend folder:

```
toucan-bot/
├── pom.xml                       (parent: packaging=pom, modules=bot, backend)
├── README.md
├── LICENSE
├── .gitignore
├── bot/
│   ├── pom.xml                   (JDA bot, shaded executable jar)
│   └── src/main/java/io/github/jacobbulicek/toucanbot/...
├── backend/
│   ├── pom.xml                   (Spring Boot 3 REST backend)
│   ├── launchd/
│   │   └── dev.jacobbulicek.toucanbot-backend.plist
│   └── src/main/{java,resources}/...
└── frontend/                     (NOT a Maven module)
    ├── package.json              (Vite + React + TS + Tailwind + shadcn/ui)
    ├── tailwind.config.js
    ├── vite.config.ts
    └── src/...
```

The parent `pom.xml` holds the shared Java version, encoding, and `dependencyManagement` (including the Spring Boot BOM). Each module's pom inherits from it.

The frontend is not wired into Maven. Maven only builds `bot/` and `backend/`. The frontend builds with `npm`.

## Prerequisites

JDK 21 (for the Java modules), Maven 3.9 or newer, Node.js 20 or newer with npm (for the frontend), and a Discord application with a bot user.

## Build everything

From the repo root:

```
mvn -DskipTests clean package
```

That produces:

* `bot/target/toucan-bot-bot-0.1.0-SNAPSHOT.jar` (shaded executable jar with `io.github.jacobbulicek.toucanbot.ToucanBot` as `Main-Class`).
* `backend/target/toucan-bot-backend-0.1.0-SNAPSHOT.jar` (Spring Boot fat jar, launched via `java -jar`).

To build only one module: `mvn -pl bot -am clean package` or `mvn -pl backend -am clean package`.

For the frontend:

```
cd frontend
npm install
npm run build
```

That emits a static bundle in `frontend/dist/`.

## Run the bot

The bot module is unchanged from the original single-module scaffold. It reads `DISCORD_BOT_TOKEN` from the environment or from a `.env` file in the working directory.

Copy the template and fill it in:

```
cp bot/src/main/resources/.env.example bot/.env
```

Required: `DISCORD_BOT_TOKEN`. Optional: `DEV_GUILD_ID` (instant slash-command registration in one guild) and `JOIN_LOG_CHANNEL_ID` (channel for join messages).

Then run the shaded jar:

```
java -jar bot/target/toucan-bot-bot-0.1.0-SNAPSHOT.jar
```

You should see `Toucan Bot is online as YourBotName` and `/ping` should answer in your dev guild.

## Run the backend

The backend binds to `127.0.0.1` on port 8080 by default (override the port with `app.server-port`) and writes its SQLite database to `~/.toucan-bot/data/warnings.db`, which the backend creates on first boot. Binding to loopback means the service is reachable only from the same machine; see the "Security" section for the rationale.

The backend requires an API key. It reads `TOUCAN_API_KEY` from its process environment and refuses to start if that value is unset or blank, so it can never come up with authentication effectively disabled. Generate a long random key and export it before running:

```
export TOUCAN_API_KEY=$(openssl rand -hex 32)
```

`backend/.env.example` is a template for keeping that value. Copy it to `backend/.env` and fill it in. Spring Boot does not load `.env` files automatically, so export the value into your shell (or set it in the launchd plist, see below) before starting the backend.

Quick local run:

```
java -jar backend/target/toucan-bot-backend-0.1.0-SNAPSHOT.jar
```

Health: `http://localhost:8080/actuator/health` (open, no key required). Info: `http://localhost:8080/actuator/info` (requires the key).

For day-to-day Spring Boot development (live reload, faster startup), `mvn -pl backend spring-boot:run` from the repo root is fine as long as `TOUCAN_API_KEY` is set in the environment, but the production-like way is the jar plus launchd (next section).

## 24/7 backend setup (launchd)

The repo ships a launchd plist template at `backend/launchd/dev.jacobbulicek.toucanbot-backend.plist`. It is a template: do not point launchd at the file in the repo, copy it to `~/Library/LaunchAgents/` first, then edit the absolute path to the backend jar so it matches where you actually cloned the repo.

First build the backend jar:

```
mvn -pl backend -am -DskipTests clean package
```

Then install and start the launchd agent:

```
mkdir -p ~/Library/LaunchAgents ~/.toucan-bot/logs ~/.toucan-bot/data
cp backend/launchd/dev.jacobbulicek.toucanbot-backend.plist ~/Library/LaunchAgents/

# Edit ~/Library/LaunchAgents/dev.jacobbulicek.toucanbot-backend.plist
# 1. Update the ProgramArguments path to the absolute path of your backend jar.
# 2. Add TOUCAN_API_KEY to the EnvironmentVariables dict (see note below).

launchctl bootstrap gui/$(id -u) ~/Library/LaunchAgents/dev.jacobbulicek.toucanbot-backend.plist
launchctl kickstart -k gui/$(id -u)/dev.jacobbulicek.toucanbot-backend
```

The backend needs `TOUCAN_API_KEY` in its environment, and launchd does not inherit your shell environment. Add the key to the `EnvironmentVariables` dict in your copy of the plist (the one under `~/Library/LaunchAgents/`, never the template in the repo):

```
<key>EnvironmentVariables</key>
<dict>
    <key>PATH</key>
    <string>/usr/local/bin:/usr/bin:/bin:/usr/sbin:/sbin</string>
    <key>TOUCAN_API_KEY</key>
    <string>your-long-random-key-here</string>
</dict>
```

Because that copy of the plist then holds a real secret, keep it readable only by your account (`chmod 600 ~/Library/LaunchAgents/dev.jacobbulicek.toucanbot-backend.plist`) and never copy the edited file back into the repo. Reload the agent (`launchctl bootout` then `bootstrap` again) after editing so the change takes effect.

Tail the logs to verify it is up:

```
tail -f ~/.toucan-bot/logs/backend.out.log ~/.toucan-bot/logs/backend.err.log
```

To stop and unload the agent:

```
launchctl bootout gui/$(id -u)/dev.jacobbulicek.toucanbot-backend
```

`RunAtLoad=true` and `KeepAlive=true` together mean the backend starts on login and is restarted automatically if it crashes.

## Frontend

The dashboard is a Vite + React 18 + TypeScript app styled with Tailwind CSS and shadcn/ui, dark mode by default. It uses TanStack Query for data fetching and Recharts for the chart.

```
cd frontend
cp .env.example .env
npm install
npm run dev
```

`npm run dev` starts Vite on `http://localhost:5173`. The Vite dev server reads `VITE_API_BASE_URL` (default `http://localhost:8080`) for where the backend lives.

`npm run build` produces a static bundle in `frontend/dist/` that you can serve from any static host.

On load the dashboard shows a key-entry screen. Paste the same value the backend uses for `TOUCAN_API_KEY` and click Connect. The key is held in `sessionStorage`, so it survives a page refresh within the tab but is cleared when the tab closes, and it is sent as an `Authorization: Bearer` header on every backend call. If the backend rejects the key with a `401`, the dashboard clears the stored key and returns to the key-entry screen.

The dashboard renders, top to bottom, a header (title, toucan emoji, backend version from `/actuator/info`), a server card (health from `/actuator/health`, version, session uptime), a row with three counter tiles (warnings, kicks, joins) plus a Recharts bar chart of warnings per day for the last 7 days, a lookup field for a Discord user id, a warnings table for that user with sortable columns and a per-row delete action, and an add-warning form that posts to the backend.

## Run all three locally

Three terminals:

```
# terminal 1: backend
mvn -pl backend spring-boot:run

# terminal 2: frontend
cd frontend && npm run dev

# terminal 3: bot (needs DISCORD_BOT_TOKEN etc. in the env or a bot/.env file)
java -jar bot/target/toucan-bot-bot-0.1.0-SNAPSHOT.jar
```

The dashboard opens at `http://localhost:5173`, the backend at `http://localhost:8080`. The backend already permits CORS from `http://localhost:5173` for `/api/**` and `/actuator/**` in dev.

## Backend API

All paths are relative to the backend's base URL (default `http://localhost:8080`).

Every endpoint under `/api` and the `/actuator/info` endpoint require an `Authorization: Bearer <TOUCAN_API_KEY>` header. Requests with a missing or wrong key get `401 Unauthorized` with a minimal JSON body (`{"error":"Unauthorized"}`) and no internal detail. `/api/**` is also rate limited to 100 requests per minute; requests over that limit get `429 Too Many Requests`. `GET /actuator/health` is intentionally left open so uptime monitoring works without a key.

`GET /actuator/health` returns the actuator health document (`{ "status": "UP", ... }`). This is the canonical health endpoint; the backend deliberately does not duplicate it under `/api`.

`GET /actuator/info` returns app metadata, including `info.app.name` and `info.app.version` populated from the Maven build (`@project.version@`).

`GET /api/users/{discordId}/warnings` returns a JSON array of warnings for the given Discord user id, newest first. Each item is `{ id, discordUserId, reason, moderatorId, createdAt }`.

`POST /api/users/{discordId}/warnings` accepts `{ "reason": "string", "moderatorId": "string" }`. Both fields are validated as non-blank. Returns `201 Created` with the created warning including the assigned id and the server-side `createdAt` instant.

`DELETE /api/users/{discordId}/warnings/{id}` deletes one warning. Returns `204 No Content` on success, `404 Not Found` if the id does not exist for that user.

`GET /api/stats` returns `{ "warningsToday": N, "kicksToday": N, "joinsToday": N }`. "Today" is the server's local zone (`ZoneId.systemDefault()`). `warningsToday` reflects the warnings table; `kicksToday` and `joinsToday` are 0 until the bot writes events back to the backend.

`GET /api/stats/warnings-by-day?days=7` returns a list of `{ "date": "YYYY-MM-DD", "count": N }` covering the last `days` days (default 7), including days with zero warnings.

## Security

The security posture here is deliberately more thorough than a local-only tool strictly needs. The goal is a design that is fully thought through and easy to extend toward a real deployment.

### Threat model

Toucan Bot runs as a 24/7 background service on a single headless Mac used by one person. The backend and dashboard are not meant to be reachable from other machines. The realistic concerns are therefore another process on the same machine reaching the backend, a secret (the Discord bot token or the backend API key) leaking through a commit or a log, and the backend leaking internal detail in error responses. The protections below address those concerns. Defending against a fully compromised host or a malicious local administrator is out of scope: anything running as the user can already read the user's files and environment.

### What is protected

The backend requires an API key on every request under `/api/**` and on `/actuator/info`. The client sends `Authorization: Bearer <key>`, and the backend compares it against `TOUCAN_API_KEY` from its environment with a constant-time comparison (`MessageDigest.isEqual`) so a wrong key cannot be recovered by timing the response. If `TOUCAN_API_KEY` is unset or blank the backend refuses to start, so it can never come up with authentication effectively disabled. `GET /actuator/health` is left open on purpose so uptime monitoring works without the key; it exposes only an up or down status.

The backend binds to `127.0.0.1`. Even if a port were forwarded or exposed by mistake, the service cannot accept a connection from another host because it is not listening on a routable address. This is belt and suspenders alongside the API key. A real multi-host deployment would change this: the loopback bind would have to open up, and the service should then sit behind a reverse proxy that terminates TLS, so traffic (including the bearer token) is encrypted in transit and the application is never directly exposed.

`/api/**` is rate limited to 100 requests per minute, keyed per API key and falling back to client IP, using an in-memory Bucket4j bucket. Requests over the limit get `429 Too Many Requests`. This blunts runaway clients and brute-force attempts.

Error responses are hardened. Stack traces, exception class names, and exception messages are stripped from error bodies (`server.error.include-stacktrace: never`, `include-message: never`, `include-exception: false`), and the auth and rate-limit rejections return a minimal JSON body with no internal detail.

Secrets stay out of the repository. `.env` files are gitignored, only `.env.example` templates with empty placeholders are tracked, and no real Discord token or API key appears in any tracked file.

On the Discord side, the bot keeps its existing command authorization unchanged. Slash commands are registered with `DefaultMemberPermissions` so Discord hides them from members who lack the permission, and each command handler independently re-checks the invoker's permission and the role hierarchy before acting. For example, `/kick` verifies the invoker holds `KICK_MEMBERS`, that the bot holds it, and that neither the bot nor the invoker is acting on a member whose role sits at or above their own (`canInteract`). This security work did not touch those checks.

### Residual risks

These are known tradeoffs, accepted for a local single-user tool.

The dashboard stores the API key in `sessionStorage`. That is convenient and clears itself when the tab closes, but `sessionStorage` is readable by any JavaScript running on the page, so a cross-site scripting bug would expose the key. For a local, single-user dashboard with no third-party scripts this is an acceptable tradeoff. A production app would not put a bearer token in `sessionStorage` at all; it would use an httponly, secure cookie issued by a real login flow, so page JavaScript can never read the credential.

Warnings carry a `moderatorId` that is supplied by whoever fills in the form, or later by the bot. It is self-reported: the backend has no authenticated user identity to attribute the action to, so the field records who the caller claims to be, not a verified subject. Once the backend has real per-user authentication, `moderatorId` should be derived from the authenticated subject instead of trusted from the request body.

The Discord permission checks gate commands by Discord role and permission, not by individual identity. A compromised or malicious Discord account that legitimately holds moderator permissions can still run the moderation commands. That is inherent to how Discord authorization works; the mitigation lives in Discord (server owners managing who holds moderator roles and requiring 2FA), not in this bot.

### Operational practices

Treat the Discord bot token and `TOUCAN_API_KEY` as the two secrets that matter. If either is exposed (committed by accident, pasted into a log, shared in a screenshot), rotate it.

To rotate the Discord bot token, open the Discord Developer Portal, select the application, go to the Bot tab, and use Reset Token. Put the new value in `bot/.env` and restart the bot. The old token stops working immediately.

To rotate `TOUCAN_API_KEY`, generate a new value with `openssl rand -hex 32`, update it everywhere it is set (the backend's environment or launchd plist, `backend/.env`, and `bot/.env` once the bot calls the backend, since the two must share the same value), and restart the backend. Any client still using the old key gets `401`, and the dashboard sends the user back to the key-entry screen.

## Roadmap

Bot side: `/ban`, `/mute` and `/unmute` via Discord's timeout, `/warn` backed by calls to the backend (currently the bot module does not call the backend; that wiring is the next step), `/purge`, auto-mod regex filters, and an audit-log channel. Backend side: `kicks` and `joins` event tables so the today-counts reflect real bot events, per-guild config, and an authenticated bot-to-backend transport. Frontend side: filters and pagination on the warnings table, a per-guild selector, charts for kicks and joins once those tables exist, and a production CORS configuration.

## License

MIT, see `LICENSE`.
