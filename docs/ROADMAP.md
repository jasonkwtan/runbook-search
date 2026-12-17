# Runbook Search roadmap

Runbook Search helps on-call engineers find answers in runbooks they can access and follow citations to the exact revision. Success means an engineer can verify the answer, see when evidence is missing, and rely on access rules even when the search index is behind.

## Scope and starting point

The two learning goals are distributed systems and retrieval-augmented generation (RAG). Use Spring Boot, PostgreSQL, and Kafka to study what users see when the database and search index disagree or a component fails. Then measure how retrieval quality affects the answers a model can support.

The [project brief](../README.md) defines the first milestone around two teams, two runbooks, and a Spring Boot reader app. Use fixed local identities and permissions for the experiments. Adopt LoginGuard’s tested Spring Boot session integration when it is ready. Runbook Search owns document permissions and, eventually, tool execution permissions.

## Delivery phases

| Phase | Build or exercise | Evidence to close the phase |
| --- | --- | --- |
| 1 · Reliable revision indexing | Start with one committed revision reaching keyword search through Kafka. Store the revision and its outgoing event in the same PostgreSQL transaction. Run the Spring Boot consumer independently so it can fail or restart while uploads continue. | Stop Kafka during a write and confirm the event arrives after recovery. Replay duplicate and older events and confirm the index converges on the latest committed revision. Verify that deletes and access revocation take effect while indexing lags. |
| 2 · Retrieval and RAG | Establish a keyword-search baseline. Compare chunking and embedding-based retrieval on the same runbooks. Give the model authorized, current passages and have it cite exact revisions or abstain when evidence is insufficient. | Measure whether retrieval finds the expected evidence, then score answer support, citation accuracy, abstention, access isolation, latency, and cost. Compare direct search and generated answers on the same questions. |
| 3 · Fault isolation and recovery | Trace a revision from the API through Kafka to the indexer. Observe API latency, consumer lag, and recovery during indexing bursts, a worker restart, and a backfill. | Demonstrate which requests can continue during an indexer outage and how long recovery takes. Use those measurements to decide whether additional deployment boundaries would help. |

Phase 2 starts with 24 cases across answerable questions, insufficient evidence, superseded instructions, and cross-team or revoked access. Record the expected response, allowed supporting revisions, and any forbidden evidence per case. Treat unauthorized text in a result, citation, or model input as a failed run.

## Permissions and freshness contract

| Situation | Expected behavior |
| --- | --- |
| The reader has access and the current revision is indexed | Return evidence with a citation to that exact revision. Recheck access when opening the citation. |
| A newer revision is committed and indexing is pending | For the first experiment, withhold stale evidence and show an indexing status to authorized readers. |
| The reader lacks access or access has been revoked | Exclude the runbook from results, citation access, and model inputs even if the index still contains it. |
| The runbook is deleted | Withhold its content as soon as the deletion is visible to the reader app. Once indexing catches up, replay must leave the runbook absent. |
| The available evidence is insufficient | Say so. Direct search can still show relevant authorized results, and generated answers should abstain from unsupported claims. |

Use authoritative permission and revision checks before returning evidence or adding it to a model prompt. An edit supplies the revision it started from. The source locks the runbook and appends the next revision only if that starting revision is still current. An editor whose write is rejected reloads before retrying. Tests read committed revision rows to establish the accepted order.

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
