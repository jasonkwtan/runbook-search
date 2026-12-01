CREATE TABLE runbooks (
    id UUID PRIMARY KEY,
    title TEXT NOT NULL CHECK (length(btrim(title)) > 0)
);

CREATE TABLE runbook_revisions (
    runbook_id UUID NOT NULL REFERENCES runbooks (id) ON DELETE CASCADE,
    revision INTEGER NOT NULL CHECK (revision > 0),
    body TEXT NOT NULL,
    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (runbook_id, revision)
);
