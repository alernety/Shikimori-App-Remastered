# 0006 — ImageQueryBatcher: debounced batched image resolution

Status: accepted (2026-12-15)

## Context

List screens bind many image URLs at once. Resolving each URL with a
separate GraphQL query would flood the network during scrolling.

## Decision

`ImageQueryBatcher` batches image URL resolution per entity type
(anime/manga/character/person) into a single GraphQL query with
comma-separated ids:

- Calls arriving within a short window are debounced; batching fires one
  main-loop frame later so RecyclerView bindings in the same frame are
  collected together.
- Successfully resolved URLs are cached per `(entityType, entityId)`.
- **Failures are not cached** — a retry mechanism with exponential
  backoff (2s → 60s) re-queries them.
- `GlideImageLoader` uses a two-phase load: the REST URL is shown
  immediately so the user sees something, then upgraded to the
  higher-quality GraphQL-batcher URL only if the batcher found a
  different URL. The upgrade is skipped if the `ImageView` was recycled
  and repurposed for a different entity.

## Consequences

- Image quality can lag one frame behind scroll; acceptable.
- Never cache failed resolutions in the batcher.
