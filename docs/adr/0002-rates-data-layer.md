# 0002 — Rates data layer: GraphQL reads, REST mutations

Status: accepted (2026-12-15)

## Context

Read endpoints were migrated to Shikimori GraphQL; the v1 REST API remains
for mutations and for queries GraphQL cannot express.

## Decision

- **Reads** (`getUserRates`, `getAnimeRates`, `getMangaRates`) use
  `UserRatesQuery` via Apollo, with REST fallback on failure.
  `getRate` stays on REST (no GraphQL equivalent).
- **Mutations** (create/update/delete/sync/increment) stay on REST
  via `UserApi`.
- `UserRatesQuery` does not support `targetId` filtering and only accepts a
  single status value; those shapes fall back to REST or use a partial
  Anime/Manga domain query.
- The Shikimori v1 REST `page` parameter acts as an **offset** (skip N
  items), unlike GraphQL's page-based pagination. The REST fallback
  recalculates the offset from the page number.
- `RatesRepositoryImpl.syncRate(id)` may only be called for the
  authenticated user's own rate.
- Episode counts are incremented by `SeriesSyncInteractor.updateRate()`
  before `incrementAnimeRate()` runs, so that path only syncs the
  ANIME_RATE table. `syncPatch` reads the actual watched-episode count
  from items, not from the change set.
- `RateFragment.showData` closes the drawer on every bind — a fix for
  auto-scroll-on-sort.

## Consequences

- Two network stacks for rates; fallbacks must be kept in sync when the
  GraphQL schema grows.
- Callers of `syncRate(id)` must guarantee ownership.
