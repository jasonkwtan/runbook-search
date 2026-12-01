package migrations

import (
	"context"
	_ "embed"
	"errors"
	"fmt"
	"hash/crc32"
	"strings"

	"github.com/jackc/pgx/v5"
	"github.com/jackc/pgx/v5/pgxpool"
)

//go:embed V1__create_runbooks.sql
var initialSchema string

// Apply initializes new databases and adopts version 1 from the Spring Boot baseline.
func Apply(ctx context.Context, pool *pgxpool.Pool) error {
	return pgx.BeginFunc(ctx, pool, func(tx pgx.Tx) error {
		// Serialize initialization on this database across Go processes.
		if _, err := tx.Exec(ctx, `SELECT pg_advisory_xact_lock(1823391534, 1)`); err != nil {
			return err
		}
		if _, err := tx.Exec(ctx, `CREATE TABLE IF NOT EXISTS public.runbook_search_schema_migrations (version integer PRIMARY KEY)`); err != nil {
			return err
		}
		var applied bool
		if err := tx.QueryRow(ctx, `SELECT EXISTS (SELECT FROM public.runbook_search_schema_migrations WHERE version = 1)`).Scan(&applied); err != nil || applied {
			return err
		}

		var legacy bool
		if err := tx.QueryRow(ctx, `SELECT to_regclass('public.flyway_schema_history') IS NOT NULL`).Scan(&legacy); err != nil {
			return err
		}
		if legacy {
			if err := validateFlywayV1(ctx, tx); err != nil {
				return err
			}
		} else if _, err := tx.Exec(ctx, initialSchema); err != nil {
			return err
		}
		_, err := tx.Exec(ctx, `INSERT INTO public.runbook_search_schema_migrations (version) VALUES (1)`)
		return err
	})
}

func validateFlywayV1(ctx context.Context, tx pgx.Tx) error {
	// Flyway computes CRC32 over UTF-8 lines with line endings removed.
	checksum := int32(crc32.ChecksumIEEE([]byte(strings.ReplaceAll(initialSchema, "\n", ""))))
	var matching bool
	if err := tx.QueryRow(ctx, `SELECT count(*) = 1 AND coalesce(bool_and(
		version = '1' AND script = 'V1__create_runbooks.sql' AND checksum = $1 AND success), false)
		FROM public.flyway_schema_history WHERE version IS NOT NULL`, checksum).Scan(&matching); err != nil {
		return fmt.Errorf("read Flyway migration history: %w", err)
	}
	if !matching {
		return errors.New("database does not have the expected Runbook Search Flyway version 1")
	}
	return nil
}
