# Runbook Search

Runbook Search is a planned internal tool for on-call engineers. Ask a question, get an answer grounded in runbooks your team can read, and follow a citation to the exact revision. If the available documents do not support an answer, the app should say so.

## First milestone

Use two teams, two runbooks and a Spring Boot reader app. Plan to adopt LoginGuard's session integration once available. Enforce document permissions in this app before returning text or adding it to a model prompt. Keep permission checks and ingest experiments runnable with local fixtures while LoginGuard develops independently.

## Learning questions

- **Concurrency.** Two editors update one runbook while an indexing worker is paused. Can the index converge on the newest committed revision if Kafka events repeat or arrive late? Test concurrent updates, deletion, replay and revocation with controlled interleavings.
- **LLMs and retrieval.** Compare direct document search with retrieval-augmented answers on a fixed set of questions. Measure citation correctness, answer support, abstention, latency and cost. Recheck permissions and revision freshness when retrieving evidence.
- **Service boundaries.** Start with a query API and an asynchronous indexer. Separate processes when independent scaling, isolated failures or different release cycles justify the operational cost. Record the trade-off before adding another service.

## First demonstration

Pause the indexer, update a runbook twice and revoke one reader's access. Resume indexing and replay an event. An authorized reader should get the latest indexed revision with a citation. The revoked reader should have no access even while the index lags. Define the expected freshness behavior before implementing it.

This project has its own release schedule. Kafka, retrieval and LLM evaluation belong here. LoginGuard owns the reusable authentication integration. Infrastructure and model-provider choices are open.
