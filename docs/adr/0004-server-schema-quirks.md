# 0004 — Shikimori server and schema quirks

Status: accepted (2026-12-15)

## Context

The Shikimori REST/GraphQL APIs and a few Android library behaviors force
workarounds that are invisible from the call sites.

## Decision

- **limit+1 pagination**: the comment and topic list endpoints return
  `limit + 1` elements when a next page exists. Repositories mask this
  with `take(limit)` (`CommentRepositoryImpl`, `TopicRepositoryImpl`,
  user-history paths). Tracked as an issue to fix at the source.
- **History target type**: the user-history response has no explicit
  anime/manga type field; the image URL path contains `anime`/`manga` and
  is used to detect the target type.
- **Gson type erasure**: generic deserialization does not work for any
  class besides `String` in these serializators; fields are read
  manually (same root cause as
  stackoverflow.com/questions/40850733 — doubles deserialized as ints).
- **Enum gaps**: domain `MangaType.LIGHT_NOVEL` has no corresponding
  Apollo `MangaKindEnum` value; GraphQL comment responses do not include
  `textHtml`. Mappings tolerate the gaps (`UNKNOWN`/fallbacks).
- **App-only enum values**: `Type.TOPIC`, `Type.COMMENT`, `Type.UNKNOWN`
  exist only in the app; they are not Shikimori API values.
- **`Html.fromHtml` trims leading whitespace**: `ShikimoriTextView`
  prepends a space when the source text starts with one.
- **Null-vs-empty**: GraphQL list mappings return null for empty lists to
  match the API's null expectations.

## Consequences

- Pagination masks must be kept when adding list endpoints.
- Do not add `LIGHT_NOVEL`-dependent logic without an Apollo schema change.
