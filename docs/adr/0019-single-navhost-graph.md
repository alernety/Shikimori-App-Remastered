# A single NavHost graph carries the tab routes and the inner-screen routes

The Compose shell's `NavHost` becomes the app's only navigation system. The five tab routes keep the existing selection machinery, and every inner screen becomes a destination on the same graph with typed arguments: primitive ids stay primitives (`{animeId}`), composite payloads are the existing `Parcelable` data classes (`MangaNavigationData`, `SeriesNavigationData`, `CommonNavigationData`, `ChronologyNavigationData`, `UserHistoryNavigationData`), and the forum payload is an `EnumType`. `MainStateHolder` keeps ownership of tab semantics — selected tab, root action, exit confirmation — against this one navigation controller; per-tab back stacks survive a switch through save-and-restore of each tab's stack, back pops the inner stack first and only then asks to confirm exit, re-tapping a root clears that tab's stack, and tabs are switched, never backed out of. Activity screens (web, share, screenshots, players, settings, auth) remain activities, launched by direct intent from call sites. This fulfills ADR-0011's exit clause — "Cicerone is deleted when the last fragment screen is migrated": the Cicerone dependency, the per-tab fragment hosts, the `KeyScreen` routing-key model, and the router bridges are deleted, and cross-tab hand-offs (search query, pending rate data) become typed route arguments, superseding ADR-0017's shell-event stash channel.

## Considered Options

- Nested per-tab `NavHost`s beneath the shell graph: rejected — keeps two navigation systems and splits back-stack semantics across hosts.
- Keep Cicerone below the Compose shell (ADR-0011): rejected — leaves the untyped `KeyScreen`/`Any?` hand-off channel and a second router per tab; the last fragment screen is migrated, so the exit clause fires.
- kotlinx.serialization type-safe route objects: rejected — the composite payloads are existing `Parcelable` domain types, not serializable; typed `navArgument`s carry them without a second serialization model.

## Consequences

- One graph, one back stack per tab: tab stacks survive switches, and back/exit confirmation behave exactly as before.
- Navigation payloads are typed route arguments; the per-key casts and the shell-event stash disappear.
- Cicerone, the per-tab fragment hosts, `KeyScreen`, `RouteHolder`, and the router DI providers are deleted; the frozen `TabHost` surface keeps the shell testable without a router.
- Activity-based screens are unaffected; they launch by direct intent from call sites.