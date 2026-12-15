# 0005 — Genres: GraphQL with silent XML fallback

Status: accepted (2026-12-15)

## Context

Search filters need genre lists. GraphQL provides fresh server data; XML
resources provide an always-available offline baseline.

## Decision

`FilterSourceImpl` triggers an async GraphQL preload for genres so
subsequent calls use fresh server data. On failure it silently keeps the
XML-based fallback — genre fetch errors are non-fatal for filtering, so
they are never surfaced to the user.

## Consequences

- A stale genre list is acceptable; a crash over genres is not.
- GraphQL genre failures are invisible by design; debug via logs only.
