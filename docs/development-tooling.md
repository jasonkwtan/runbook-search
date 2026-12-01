# Runbook Search development tooling

The [README](../README.md#development) describes the WSL checks. The locked Java and Node toolchains, Maven Wrapper, and npm lockfile are shared by contributors and CI.

| Area | Local command or workflow | Coverage |
| --- | --- | --- |
| Backend | `just backend-test` | PostgreSQL/Flyway integration, default-deny API tests, Checkstyle, Error Prone, Spotless, and SpotBugs. JaCoCo and PMD reports support review. |
| Frontend | `just frontend-test` | Prettier, Oxlint, Vitest with coverage, the TypeScript compiler, and the production build. |
| Browser | `just browser-test` | Chromium checks the landing page against the live backend. axe checks automated accessibility rules. |
| Security | [CI](../.github/workflows/ci.yml) and [CodeQL](../.github/workflows/codeql.yml) | Gitleaks scans Git history. Trivy scans dependencies and infrastructure. CodeQL analyzes Java, JavaScript/TypeScript, and workflows. |

Apply formatting from the repository root.

```bash
mise exec -- ./backend/mvnw -f backend/pom.xml spotless:apply
mise exec -- npm --prefix frontend run format
```

To enable the local Git checks, install [pre-commit](https://pre-commit.com/#installation) in WSL, then run the following commands. The hooks check YAML and leftover merge conflict markers.

```bash
pre-commit install
pre-commit run --all-files
```

## Pull requests

Open a pull request to change `main`. Use a [Conventional Commit title](../CONTRIBUTING.md#commits-and-pull-requests). The main branch rules require the backend, frontend, browser, security, and PR title checks, plus CodeQL analysis. The CI runs attach test and scan reports. [GitHub Actions](https://github.com/jasonkwtan/runbook-search/actions)
