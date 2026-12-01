default:
    @just --list

# Start PostgreSQL and wait until it is healthy.
db-up:
    docker compose up -d --wait postgres

# Stop PostgreSQL and preserve its data volume.
db-down:
    docker compose stop postgres

# Follow PostgreSQL logs.
db-logs:
    docker compose logs -f postgres

# Start the Go backend.
backend-run:
    direnv exec . mise exec -- go -C backend run ./cmd/runbook-search

# Run backend tests and verification checks.
backend-test:
    cd backend && test -z "$(mise exec -- gofmt -l cmd internal migrations)"
    mise exec -- go -C backend vet ./...
    direnv exec . env RUNBOOK_TEST_POSTGRES=1 mise exec -- go -C backend test -race -count=1 -coverprofile=coverage.out ./...
    mise exec -- go -C backend build ./...

# Start the Vite development server.
frontend-dev:
    mise exec -- npm --prefix frontend run dev

# Build the frontend.
frontend-build:
    mise exec -- npm --prefix frontend run build

# Run frontend formatting, lint, component tests, coverage and build.
frontend-test:
    mise exec -- npm --prefix frontend run verify

# Run the browser and accessibility tests with the Go backend and Vite preview.
browser-test: frontend-build
    direnv exec . mise exec -- npm --prefix frontend run test:e2e

# Verify both projects.
test: backend-test frontend-test
