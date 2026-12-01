package database

import (
	"context"
	"errors"
	"net"
	"net/url"
	"os"

	"github.com/jackc/pgx/v5/pgxpool"
)

// Open configures the pool for the local PostgreSQL instance.
func Open(ctx context.Context) (*pgxpool.Pool, error) {
	database := os.Getenv("POSTGRES_DB")
	user := os.Getenv("POSTGRES_USER")
	password := os.Getenv("POSTGRES_PASSWORD")
	if database == "" || user == "" || password == "" {
		return nil, errors.New("set POSTGRES_DB, POSTGRES_USER and POSTGRES_PASSWORD")
	}
	port := os.Getenv("POSTGRES_PORT")
	if port == "" {
		port = "25432"
	}
	address := url.URL{
		Scheme:   "postgres",
		User:     url.UserPassword(user, password),
		Host:     net.JoinHostPort("127.0.0.1", port),
		Path:     "/" + database,
		RawQuery: "sslmode=disable",
	}
	config, err := pgxpool.ParseConfig(address.String())
	if err != nil {
		return nil, errors.New("invalid local PostgreSQL configuration")
	}
	return pgxpool.NewWithConfig(ctx, config)
}
