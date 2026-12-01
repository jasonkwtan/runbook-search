# Runbook Search roadmap

Runbook Search helps on-call engineers find answers in runbooks they can access and follow citations to the exact revision. Success means an engineer can verify the answer, see when evidence is missing, and rely on access rules even when the search index is behind.

## Scope and starting point

The [README](../README.md) describes the current verified baseline. The React and TypeScript landing page calls a Go health endpoint backed by PostgreSQL. The first indexing experiment still uses two teams, two runbooks, and fixed local identities and permissions.

## Service boundaries

| Component | Responsibility |
| --- | --- |
| React and TypeScript frontend | Call the Runbook Search API and display results, exact-revision citations, and service status. |
| Runbook Search in Go | Own the query API, runbook and revision data, document authorization, and the Kafka indexing worker. Keep the query and worker responsibilities distinct while starting with one Go project and one backend deployment. |
| LoginGuard in Java and Spring Boot | Provide sign-in and session management as a separate service once a cross-service authentication interface is ready. |

Keep the first indexing milestone runnable with local identities. At integration, agree on how Go verifies the signed-in identity over a service boundary. Evaluate a session-check endpoint and short-lived signed tokens against the required timing for logout and session revocation. Document what happens when identity verification is unavailable. Runbook Search checks document and execution permissions using the verified identity.

## Delivery phases

| Phase | Build or exercise | Evidence to close the phase |
| --- | --- | --- |
| 0 · Port the baseline to Go | Reproduce `GET /api/health` and its default-deny boundary. Verify the existing PostgreSQL schema on a fresh database and an already initialized local database. Adapt backend CI and CodeQL coverage for Go. | The React landing page and existing browser and accessibility checks pass against Go. Local startup and backend CI are repeatable. |
| 1 · Kafka indexing and concurrency | In Go, exercise concurrent indexing across runbooks while keeping each runbook’s index at its latest committed revision. Test competing edits, late and duplicate events, consumer restart and replay, deletion, and access revocation using controlled checkpoints. | The first milestone scenario is repeatable. The index converges on the latest committed revision, and a stale event cannot restore deleted content. A revoked reader loses access even while the index lags. |
| 2 · Compare search and LLM answers | Run direct retrieval and retrieval-augmented answers against the same corpus, access rules, and fixed question set. | Report usable results, exact-revision citation accuracy, claim support, appropriate abstention, access isolation, median and p95 latency, and cost per query. Use the results to decide where generated answers help. |
| 3 · Evaluate separate deployments | Keep the query API and asynchronous indexer distinct in responsibility. Exercise indexing bursts, a worker restart, and a backfill alongside normal queries. | Record query latency, indexing lag, and recovery time. Split the Go API and worker deployments if isolated failures, separate scaling, or recurring release conflicts show a benefit that outweighs the added operating cost. |
| Integration · Connect LoginGuard when ready | Wire the Go API to LoginGuard’s Java authentication service. Keep the local identity fixture for standalone development. | A signed-in reader can use the Go API. Invalid identities are denied, logout and session revocation meet the agreed timing, and cross-team access stays denied. |

Phase 2 starts with 24 cases across answerable questions, insufficient evidence, superseded instructions, and cross-team or revoked access. Record the expected response, allowed supporting revisions, and any forbidden evidence per case. Treat unauthorized text in a result, citation, or model input as a failed run.

## Permissions and freshness contract

| Situation | Expected behavior |
| --- | --- |
| The reader has access and the current revision is indexed | Return evidence with a citation to that exact revision. Recheck access when opening the citation. |
| A newer revision is committed and indexing is pending | For the first experiment, withhold stale evidence and show an indexing status to authorized readers. |
| The reader lacks access or access has been revoked | Exclude the runbook from results, citation access, and model inputs even if the index still contains it. |
| The runbook is deleted | Withhold its content as soon as the deletion is visible to the reader app. Once indexing catches up, replay must leave the runbook absent. |
| The available evidence is insufficient | Say so. Direct search can still show relevant authorized results, and generated answers should abstain from unsupported claims. |

Use authoritative permission and revision checks before returning evidence or adding it to a model prompt. Record how concurrent edits are accepted or rejected at the source and how the tests determine which revisions actually committed.

## First milestone acceptance scenario

Reset the two-team fixture for each run. Readers A and B start with access to one runbook at revision 1. The second team’s runbook is an isolation control. Give each revision distinct text so stale content is easy to detect.

1. Pause the indexer. Have two editors start from revision 1 and submit their edits. If one edit is rejected as stale, have that editor reload and resubmit. Record the committed order and confirm revision 3 is current.
2. Revoke reader B’s access before resuming the worker. Reader B receives no target text or citation. Reader A sees that the current revision is still indexing. Neither reader can retrieve the second team’s runbook.
3. Resume indexing. Restart the consumer after it writes revision 3 and before it records progress. Replay revision 3 and deliver revision 2 late. Reader A receives revision 3 with an exact citation. Reader B still receives no target evidence, including through a previously issued citation.
4. Delete the runbook and check that its text disappears from reader A’s results. After indexing catches up, replay a pre-delete event and confirm the runbook stays absent.

The planning milestone closes when the team records the source write policy, expected responses at each checkpoint, and how to pause, restart, and replay repeatably. Kafka configuration, storage, retrieval methods, model provider, and deployment choices remain open for the experiments.

## Follow-up · AI agents that execute runbooks

Start with one runbook and a read-only AI agent. For an indexing-lag runbook, the agent can check worker health and consumer lag, use the observations to select the relevant branch, and cite the runbook revision behind its recommendation. Test that it stops when the evidence is inconclusive or a required tool is unavailable.

Consider state-changing steps after read-only trials pass. Expose specific actions through tools with typed inputs. The execution service checks the operator’s execution permission separately from runbook read access and verifies the target and current revision before running the action. Require approval for production changes and recheck authorization and revision at execution time. Record the initiator, approved action, target, runbook revision, and outcome.
