package migrations

import (
	"context"
	"os"
	"testing"
	"time"

	"github.com/jasonkwtan/runbook-search/backend/internal/database"
)

func TestPostgreSQLSchema(t *testing.T) {
	if os.Getenv("RUNBOOK_TEST_POSTGRES") != "1" {
		t.Skip("set RUNBOOK_TEST_POSTGRES=1 to test PostgreSQL")
	}
	ctx, cancel := context.WithTimeout(t.Context(), 15*time.Second)
	defer cancel()
	pool, err := database.Open(ctx)
	if err != nil {
		t.Fatal(err)
	}
	defer pool.Close()
	for range 2 {
		if err := Apply(ctx, pool); err != nil {
			t.Fatal(err)
		}
	}
	tx, err := pool.Begin(ctx)
	if err != nil {
		t.Fatal(err)
	}
	defer tx.Rollback(ctx)
	var id string
	if err := tx.QueryRow(ctx, `INSERT INTO public.runbooks (id, title) VALUES (gen_random_uuid(), 'Index lag') RETURNING id::text`).Scan(&id); err != nil {
		t.Fatal(err)
	}
	if _, err := tx.Exec(ctx, `INSERT INTO public.runbook_revisions (runbook_id, revision, body)
		VALUES ($1, 1, 'Check the worker.'), ($1, 2, 'Check consumer lag.')`, id); err != nil {
		t.Fatal(err)
	}
	var body string
	if err := tx.QueryRow(ctx, `SELECT body FROM public.runbook_revisions WHERE runbook_id = $1 AND revision = 1`, id).Scan(&body); err != nil {
		t.Fatal(err)
	}
	if body != "Check the worker." {
		t.Fatalf("revision 1 returned %q", body)
	}
}
