package com.runbooksearch;

import java.util.UUID;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;

@Service
class RunbookRevisionService {

    private final JdbcTemplate jdbc;

    RunbookRevisionService(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    @Transactional
    public UUID createRunbook(String title, String body) {
        var runbookId = UUID.randomUUID();
        jdbc.update("INSERT INTO runbooks (id, title) VALUES (?, ?)", runbookId, title);
        insertRevision(runbookId, 1, body);
        return runbookId;
    }

    /** Appends an edit if the runbook exists and its current revision matches the editor's base. */
    @Transactional(isolation = Isolation.READ_COMMITTED)
    public boolean appendEdit(UUID runbookId, int baseRevision, String body) {
        // Lock the parent even when the runbook has no revisions yet.
        var runbooks = jdbc.queryForList("SELECT id FROM runbooks WHERE id = ? FOR UPDATE", UUID.class, runbookId);
        if (runbooks.isEmpty()) {
            return false;
        }

        var currentRevision = jdbc.queryForObject(
                "SELECT COALESCE(MAX(revision), 0) FROM runbook_revisions WHERE runbook_id = ?",
                Integer.class,
                runbookId);
        if (currentRevision == null || currentRevision != baseRevision) {
            return false;
        }

        insertRevision(runbookId, Math.incrementExact(baseRevision), body);
        return true;
    }

    private void insertRevision(UUID runbookId, int revision, String body) {
        jdbc.update(
                "INSERT INTO runbook_revisions (runbook_id, revision, body) VALUES (?, ?, ?)",
                runbookId,
                revision,
                body);
    }
}
