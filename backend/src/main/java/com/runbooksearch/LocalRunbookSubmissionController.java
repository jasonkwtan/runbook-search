package com.runbooksearch;

import java.util.UUID;
import org.springframework.context.annotation.Profile;
import org.springframework.http.HttpStatus;
import org.springframework.security.web.csrf.CsrfToken;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

@Profile("local-submission")
@RestController
class LocalRunbookSubmissionController {

    private final RunbookRevisionService revisions;

    LocalRunbookSubmissionController(RunbookRevisionService revisions) {
        this.revisions = revisions;
    }

    @GetMapping("/api/runbooks/submission-token")
    SubmissionToken submissionToken(CsrfToken token) {
        return new SubmissionToken(token.getHeaderName(), token.getToken());
    }

    @PostMapping("/api/runbooks")
    @ResponseStatus(HttpStatus.CREATED)
    SubmittedRunbook submit(@RequestBody Submission submission) {
        var title = submission.title();
        var body = submission.body();
        if (invalidText(title, 200) || invalidText(body, 50_000)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Invalid runbook title or content");
        }
        return new SubmittedRunbook(revisions.createRunbook(title.strip(), body), 1);
    }

    private static boolean invalidText(String text, int maxLength) {
        return text == null || text.isBlank() || text.length() > maxLength || text.indexOf(0) >= 0;
    }

    record SubmissionToken(String headerName, String token) {}

    record Submission(String title, String body) {}

    record SubmittedRunbook(UUID id, int revision) {}
}
