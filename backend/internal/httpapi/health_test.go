package httpapi

import (
	"context"
	"errors"
	"net/http"
	"net/http/httptest"
	"testing"
)

func TestHealth(t *testing.T) {
	cases := []struct {
		name string
		err  error
		code int
		body string
	}{
		{"up", nil, http.StatusOK, `{"status":"UP"}`},
		{"down", errors.New("database connection failed"), http.StatusServiceUnavailable, `{"status":"DOWN"}`},
	}
	for _, test := range cases {
		t.Run(test.name, func(t *testing.T) {
			response := httptest.NewRecorder()
			New(func(context.Context) error { return test.err }).ServeHTTP(response, httptest.NewRequest("GET", "/api/health", nil))
			if response.Code != test.code || response.Body.String() != test.body {
				t.Fatalf("health returned %d %s, want %d %s", response.Code, response.Body, test.code, test.body)
			}
			if response.Header().Get("Content-Type") != "application/json" || response.Header().Get("Cache-Control") != "no-store" {
				t.Fatal("health should return JSON with caching disabled")
			}
		})
	}
}

func TestDefaultDeny(t *testing.T) {
	handler := New(func(context.Context) error { t.Fatal("denied request reached the database"); return nil })
	for _, request := range []struct{ method, path string }{
		{"HEAD", "/api/health"}, {"POST", "/api/health"}, {"GET", "/api/health/"},
		{"GET", "/api/health/db"}, {"GET", "/api/runbooks"}, {"GET", "/actuator/health"},
		{"GET", "/logout"}, {"GET", "/api/%68ealth"},
	} {
		response := httptest.NewRecorder()
		handler.ServeHTTP(response, httptest.NewRequest(request.method, request.path, nil))
		if response.Code != http.StatusForbidden || response.Body.Len() != 0 {
			t.Errorf("%s %s returned %d %s, want empty 403", request.method, request.path, response.Code, response.Body)
		}
	}
}
