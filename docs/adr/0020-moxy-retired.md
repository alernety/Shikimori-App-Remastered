# Moxy is retired: the MVP base chain is dead code and its tooling is not worth keeping

## Status

Accepted (2027-01)

## Context

Moxy powered the original MVP view layer: `BaseView`/`BaseNetworkView`/`BaseFragmentView` activities and fragments, `MvpDialogFragment`, and generated view-state presenters. It is wired in three costly places — the `kotlin-kapt` plugin plus `moxy-compiler` (annotation processing on every build), the `defaultMoxyStrategy`/`disableEmptyStrategyCheck` ksp arguments, and the `moxy`/`moxy-androidx` runtime dependencies.

After the Compose migration every screen owns its state in a ViewModel or Compose state holder. A repository-wide scan found zero live Moxy users outside the base chain itself: the only subclasses were `ListDialogFragment` (which never used a presenter) and the dead `MultiCheckDialogFragment`. The chain's RxJava glue (`appendLoadingLogic` extensions) had no callers either.

## Decision

- Delete the base chain: `BaseView`, `BaseNetworkView`, `BaseFragmentView`, `MvpDialogFragment`, `MultiCheckDialogFragment`, and the dead `appendLoadingLogic`/`appendLightLoadingLogic` extensions with their test.
- `ListDialogFragment` becomes a plain `DialogFragment`.
- Remove `kotlin-kapt`, the `kapt` block, the moxy ksp arguments, the moxy dependencies, and the `versions.moxy` entry.

## Considered Options

- Keep Moxy "just in case" a future screen needs view-state: rejected — Compose screens express view state declaratively; the dependency and annotation-processing cost would be paid on every build for a library nothing uses.

## Consequences

- No annotation processor remains in the build; kapt is gone, ksp stays for Hilt/Room/Apollo/Glide.
- Loading/empty/error presentation for the migrated screens is Compose state, not view-state strategies; the deleted extensions documented a blank-screen bug that no longer has a surface.
- Re-introducing Moxy would mean re-adding the plugin, deps and arguments — a deliberate, visible decision.