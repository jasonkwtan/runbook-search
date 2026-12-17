package com.runbooksearch;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("local-submission")
@Transactional
class LocalRunbookSubmissionTests {

    @Autowired
    private MockMvc mvc;

    @Autowired
    private JdbcTemplate jdbc;

    @Test
    void savesTheTitleAndFirstRevision() throws Exception {
        mvc.perform(post("/api/runbooks")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"title":"Test index lag","body":"Check consumer lag."}
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").isString())
                .andExpect(jsonPath("$.revision").value(1));

        assertThat(jdbc.queryForList("""
                        SELECT revisions.body FROM runbook_revisions revisions
                        JOIN runbooks ON runbooks.id = revisions.runbook_id
                        WHERE runbooks.title = ? AND revisions.revision = 1
                        """, String.class, "Test index lag")).containsExactly("Check consumer lag.");
    }

    @Test
    void rejectsSubmissionWithoutCsrf() throws Exception {
        mvc.perform(post("/api/runbooks")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isForbidden());
    }

    @Test
    void rejectsBlankContent() throws Exception {
        mvc.perform(post("/api/runbooks")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"title":"Test index lag","body":"  "}
                                """))
                .andExpect(status().isBadRequest());
    }
}
