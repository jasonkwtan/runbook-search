package com.runbooksearch;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.request;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.HttpMethod;
import org.springframework.test.json.JsonCompareMode;
import org.springframework.test.web.servlet.MockMvc;

@SpringBootTest
@AutoConfigureMockMvc
class HealthAccessTests {

    @Autowired
    private MockMvc mvc;

    @Test
    void reportsOnlyAggregateHealthWithoutSigningIn() throws Exception {
        mvc.perform(get("/api/health"))
                .andExpect(status().isOk())
                .andExpect(content().json("{\"status\":\"UP\"}", JsonCompareMode.STRICT));
    }

    @Test
    void deniesSubmissionWithoutTheLocalProfileEvenWithACsrfToken() throws Exception {
        mvc.perform(post("/api/runbooks").with(csrf())).andExpect(status().isForbidden());
    }

    @ParameterizedTest
    @CsvSource({
        "HEAD, /api/health",
        "GET, /api/health/db",
        "GET, /api/runbooks",
        "GET, /api/runbooks/submission-token",
        "POST, /api/health",
        "GET, /actuator/health",
        "GET, /logout"
    })
    void deniesRequestsOutsideTheHealthAllowlist(String method, String path) throws Exception {
        mvc.perform(request(HttpMethod.valueOf(method), path)).andExpect(status().isForbidden());
    }
}
