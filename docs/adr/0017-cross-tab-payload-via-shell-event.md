# Cross-tab payloads ride a shell event consumed once by the destination tab host

ADR-0011 splits navigation: the NavHost owns the tab line, each tab's Cicerone router owns the screens below it — so a screen inside one tab cannot route into another tab's stack. When a screen must switch tabs *and* hand data to the destination (the lists search entry opening the search tab with a query and content type), the payload rides the shell event `MainEvent.SelectTab(screenKey, searchData)`. `MainStateHolder` stashes `pendingSearchData` and clears it on read (`consumePendingSearchData`); the destination `TabHostFragment` consumes it in `onViewCreated`/`onResume` and `replaceScreen(KeyScreen(screenKey, data))` onto its own router.

## Considered Options

- Route directly from the source tab's Cicerone into the search tab: rejected — crosses the tab boundary ADR-0011 draws and would stack the search screen onto the wrong tab.
- NavHost route arguments: rejected — the tab root is a thin fragment host; the screens below it belong to the per-tab Cicerone router, which the NavHost never sees.

## Consequences

- `MainStateHolder` is the single channel for cross-tab data; the payload is one-shot, so re-selecting the tab does not replay it.
- Extends ADR-0011 without introducing a second navigation system.