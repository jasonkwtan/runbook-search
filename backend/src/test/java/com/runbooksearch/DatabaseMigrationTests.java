package com.runbooksearch;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.annotation.Transactional;

@SpringBootTest
@Transactional
class DatabaseMigrationTests {

    @Autowired
    private JdbcTemplate jdbc;

    @Test
    void storesAndReadsAnExactRunbookRevision() {
        var runbook = UUID.randomUUID();
        jdbc.update("INSERT INTO runbooks (id, title) VALUES (?, ?)", runbook, "Index lag");
        jdbc.update(
                "INSERT INTO runbook_revisions (runbook_id, revision, body) VALUES (?, ?, ?)",
                runbook,
                1,
                "Check the worker.");
        jdbc.update(
                "INSERT INTO runbook_revisions (runbook_id, revision, body) VALUES (?, ?, ?)",
                runbook,
                2,
                "Check consumer lag.");

        assertThat(jdbc.queryForObject(
                        "SELECT body FROM runbook_revisions WHERE runbook_id = ? AND revision = ?",
                        String.class,
                        runbook,
                        1))
                .isEqualTo("Check the worker.");
    }
}
