# Working on Runbook Search

Work from the repository root in WSL Bash. Use the [README](README.md) for setup and the [roadmap](docs/ROADMAP.md) for scope and acceptance scenarios.

## Project rules

- Keep local fixtures independent of LoginGuard. Check document permissions in Runbook Search and use the [permissions and freshness contract](docs/ROADMAP.md#permissions-and-freshness-contract) when adding a reader route, citations, or model inputs.
- Add a new versioned migration for schema changes and preserve already applied migration files. Preserve the local `.env`, database volume, and unrelated working-tree edits.
- Follow the [commit and pull request conventions](CONTRIBUTING.md). Create commits and publish changes when requested.

## Verify changes

| Change | Check |
| --- | --- |
| Backend | Run `just backend-test` against local PostgreSQL. Use a fresh test database for changes to migration behavior. |
| Frontend | Run `just frontend-test` after installing dependencies. |
| Browser or API contract | Run the relevant backend and frontend checks and `just browser-test`. |
| Documentation | Verify links and commands you add or change. |

See [development tooling](docs/development-tooling.md) for local hooks and required GitHub checks. Report the checks run and any blockers in your handoff.
