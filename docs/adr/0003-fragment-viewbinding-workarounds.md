# 0003 — Fragment lifecycle and ViewBinding workarounds

Status: accepted (2026-12-15)

## Context

Moxy's delegate lifecycle and Android's fragment/ViewBinding quirks force
several non-idiomatic patterns in the base classes.

## Decision

- **Moxy destroy path** (`MvpFragment`, `MvpDialogFragment`): `onDestroy`
  must handle three cases — activity finishing (destroy everything);
  `mIsStateSaved` (on rotation, `isRemoving()` returns true for fragments
  in the back stack — stackoverflow.com/questions/34649126); and parent
  fragments being removed (github.com/Arello-Mobile/Moxy/issues/24 —
  `isRemoving()` is only true for the direct fragment, so the parent chain
  is walked).
- **`BasePaginationView` is non-generic**: Moxy cannot handle generic
  view interfaces, so `showData(data: List<Any>)` loses type safety.
- **Nullable `_binding`**: a fragment's view can be destroyed while it is
  in the background (e.g. `AuthActivity` launched on top); every view
  access guards with `_binding ?: return`.
- **`ShikimoriMainFragment`** overrides `onCreateView` without calling
  super, so the base toolbar is never inflated — there is nothing to hide.
- **`EmbeddedPlayerActivity`**: views from `merge` layouts and from the
  player controller layout are not reachable through ViewBinding; they are
  resolved with `findViewById`.
- **`MainActivity`**: an `<include>` with an id makes ViewBinding generate
  a named child binding (`binding.includedLayoutBottomBar`).
- **`BaseFragment`** initializes base bindings without adding the base
  layout to the container (subclass layouts own inflation).

## Consequences

- Changes to Moxy base classes must preserve all three destroy cases.
- `List<Any>` pagination payloads are a known type-safety debt.
