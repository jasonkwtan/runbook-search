package com.runbooksearch;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.UUID;
import java.util.concurrent.Callable;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

@SpringBootTest
@Transactional
class DatabaseMigrationTests {

    @Autowired
    private JdbcTemplate jdbc;

    @Autowired
    private RunbookRevisionService revisions;

    @Test
    @Timeout(15)
    @Transactional(propagation = Propagation.NOT_SUPPORTED)
    void onlyOneEditFromTheSameRevisionCommits() throws Exception {
        var runbook = UUID.randomUUID();
        jdbc.update("INSERT INTO runbooks (id, title) VALUES (?, ?)", runbook, "Index lag");
        try {
            assertThat(revisions.appendEdit(runbook, 0, "Initial instructions")).isTrue();
            var start = new CountDownLatch(1);
            Callable<Boolean> edit = () -> {
                start.await();
                return revisions.appendEdit(runbook, 1, "Competing edit");
            };
            try (var editors = Executors.newFixedThreadPool(2)) {
                var first = editors.submit(edit);
                var second = editors.submit(edit);
                start.countDown();
                assertThat(first.get(5, TimeUnit.SECONDS)).isNotEqualTo(second.get(5, TimeUnit.SECONDS));
            }
            assertThat(revisions.appendEdit(runbook, 2, "Reloaded edit")).isTrue();
            assertThat(jdbc.queryForList(
                            "SELECT body FROM runbook_revisions WHERE runbook_id = ? ORDER BY revision",
                            String.class,
                            runbook))
                    .containsExactly("Initial instructions", "Competing edit", "Reloaded edit");
        } finally {
            jdbc.update("DELETE FROM runbooks WHERE id = ?", runbook);
        }
    }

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
