# NavHost shell with Cicerone nested below during the Compose migration

The app shell is becoming Compose-only: `MainActivity` renders a Material 3 `NavigationBar` over a `NavHost` of the five tab destinations, replacing `BottomTabContainer`, `fragment_tab.xml` and `LayoutBottomBarBinding`. The screens *inside* each tab stay fragments routed by Cicerone for most of the migration, so two navigation systems coexist by design: NavHost owns the tab line, Cicerone owns everything below it. Each tab destination hosts a thin per-tab `Fragment` carrying the child `FragmentManager` and the per-tab `Cicerone<Router>` that `BottomTabContainer` used to provide. Cicerone is deleted when the last fragment screen is migrated.

## Considered Options

- Compose chrome with a `FragmentContainerView` for the whole tab area and no NavHost: rejected — leaves the tab machinery as fragments and defers the shell indefinitely.
- Migrate all routing to NavHost in one ticket: rejected — would gate every screen behind the largest ticket in the migration.
- `AndroidView`-wrapped `FragmentContainerView` against the activity's `FragmentManager`: rejected — merges five per-tab back stacks into one.

## Consequences

- Back-press priority is inner Cicerone stack, then double-tap-to-exit. Tabs are switched, never backed out of; `invokeTabRootActionOrClearBackStack` becomes a NavHost navigate/popBackStack.
- `RouteHolder` keeps creating inner-screen fragments; only tab-root fragment creation goes.
- The thin per-tab `Fragment` drops `HasAndroidInjector`/`DispatchingAndroidInjector` in favour of Hilt's `@AndroidEntryPoint`.

## History

The exit clause fired: Cicerone is deleted. #160-#163 migrated the last fragment screens onto the single graph (ADR-0019), then deleted the Cicerone dependency, the per-tab fragment hosts, the routing-key model, the route-holder factory and the router DI providers. Tab routes and inner-screen routes now share one NavHost, so the two-systems-by-design arrangement this ADR describes no longer exists.
