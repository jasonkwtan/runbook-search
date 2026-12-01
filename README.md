# Runbook Search

Runbook Search is a planned internal tool for on-call engineers. Ask a question, get an answer grounded in runbooks your team can read, and follow a citation to the exact revision. If the available documents do not support an answer, the app should say so.

The baseline includes a React landing page, a Go health endpoint, and a PostgreSQL migration for runbooks and their revisions.

## Getting started

The local baseline runs a React landing page, a Go API, and PostgreSQL. Use Bash in WSL with Git, mise, direnv, just, and Docker Compose.

Clone the repository, install the locked Go and Node.js versions, and create a local configuration file.

```bash
git clone https://github.com/jasonkwtan/runbook-search.git
cd runbook-search
mise install --locked
cp -n .env.example .env
```

Set `POSTGRES_PASSWORD` in `.env` to a private local value before starting PostgreSQL. Review `.envrc`, then run the database and API.

```bash
direnv allow
docker compose up -d --wait postgres
just backend-run
```

In a second terminal from the repository root, install frontend dependencies and start Vite.

```bash
mise exec -- npm --prefix frontend ci
mise exec -- npm --prefix frontend run dev
```

Open [localhost:25173](http://localhost:25173). The page shows the result of `GET /api/health` through Vite. With the database available, the response is `{"status":"UP"}`.

## Configuration

Compose reads `.env` directly. `direnv exec .` loads the same settings for the Go backend.

| Variable | Purpose |
| --- | --- |
| `POSTGRES_DB` | Database name (example `runbook_search`) |
| `POSTGRES_USER` | Database user (example `runbook_search`) |
| `POSTGRES_PASSWORD` | Local password used to initialize the database |
| `POSTGRES_PORT` | Optional PostgreSQL host port (defaults to `25432`) |

PostgreSQL binds to IPv4 loopback and uses a separate Compose volume. The Go API listens on `18080` and Vite on `25173` so the local stack can run alongside LoginGuard. Stop the app and Vite with Ctrl+C and stop PostgreSQL with `docker compose stop postgres`.

## Development

Run these checks from the repository root after installing frontend dependencies and starting PostgreSQL.

```bash
just backend-test
mise exec -- npm --prefix frontend run verify
```

Stop the manually started API before running the browser suite. Playwright starts its own API and serves the production build on port `25174`.

```bash
mise exec -- npm --prefix frontend exec -- playwright install --with-deps chromium
mise exec -- npm --prefix frontend run build
direnv exec . mise exec -- npm --prefix frontend run test:e2e
```

Use `just --list` to see local shortcuts. See [development tooling](docs/development-tooling.md) for formatting, hooks, and CI checks and [Contributing](CONTRIBUTING.md) for pull requests.

## Architecture

The [React and TypeScript frontend](frontend/) calls the Go API through Vite. The [backend](backend/) exposes aggregate health and denies other requests by default. The Go backend applies the [initial schema](backend/migrations/) to PostgreSQL 17 and can adopt an existing database initialized by the original Flyway migration.

## Project plan

See the [roadmap](docs/ROADMAP.md) for delivery phases, the index replay acceptance scenario, and later AI agent execution.

## First milestone

Use two teams, two runbooks and a Go reader API. Plan to integrate the separate Java LoginGuard service once its authentication interface is ready. Enforce document permissions in this app before returning text or adding it to a model prompt. Keep permission checks and ingest experiments runnable with local fixtures while LoginGuard develops independently.

## Learning questions

- **Concurrency.** Two editors update one runbook while an indexing worker is paused. Can the index converge on the newest committed revision if Kafka events repeat or arrive late? Test concurrent updates, deletion, replay and revocation with controlled interleavings.
- **LLMs and retrieval.** Compare direct document search with retrieval-augmented answers on a fixed set of questions. Measure citation correctness, answer support, abstention, latency and cost. Recheck permissions and revision freshness when retrieving evidence.
- **Service boundaries.** Start with a query API and an asynchronous indexer. Separate processes when independent scaling, isolated failures or different release cycles justify the operational cost. Record the trade-off before adding another service.

## First demonstration

Pause the indexer, update a runbook twice and revoke one reader's access. Resume indexing and replay an event. An authorized reader should get the latest indexed revision with a citation. The revoked reader should have no access even while the index lags. Define the expected freshness behavior before implementing it.

This project has its own release schedule. Kafka, retrieval and LLM evaluation belong here. LoginGuard owns the reusable authentication integration. Infrastructure and model-provider choices are open.
