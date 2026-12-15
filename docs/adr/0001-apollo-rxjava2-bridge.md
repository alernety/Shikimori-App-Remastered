# 0001 — Bridge Apollo Kotlin's coroutine API to RxJava2

Status: accepted (2026-12-15)

## Context

The app's presentation layer (Moxy MVP presenters, Dagger, RxJava2 orchestration)
predates Kotlin coroutines. Apollo Kotlin only exposes suspend/coroutine APIs.
Migrating the whole app to coroutines was rejected as too large and too risky.

## Decision

`data/graphql/ApolloRx.kt` bridges the two worlds:

- `rxQuery` returns a `Single`, `rxMutation` returns a `Completable`.
- Each call launches its coroutine on `Dispatchers.IO`; the returned
  `Disposable` cancels the underlying coroutine `Job` when disposed, so Rx
  cancellation semantics are preserved.
- `CancellationException` is always rethrown — it is the coroutine
  cancellation signal and must not be converted into an error emission.

Error mapping: when Apollo returns a response with null `data` (e.g. entity
not found), `dataOrThrow()` would raise `NoDataException`, which the app's
`ErrorProcessing` does not handle — it would surface as a confusing
`TitleException` crash dialog. The bridge converts it to
`NoSuchElementException`, which `ErrorProcessing` maps to `ContentException`,
a graceful empty/not-found state.

## Consequences

- Presenters stay on RxJava2; no app-wide coroutine migration.
- Any new Apollo usage must go through `ApolloRx`, never raw `execute()`.
- New exception types from Apollo must be mapped in the bridge, not handled
  at call sites.
