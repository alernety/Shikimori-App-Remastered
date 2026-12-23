# Hilt replaces the hand-rolled Dagger graph, ahead of the Compose migration

The Compose migration needs `ViewModel` injection, and the app's DI is a hand-rolled graph — roughly 40 `@Module`s plus ~30 entry points, rooted at `App.kt`'s `DaggerAppComponent.builder().create(this).inject(this)`. We convert to Hilt in a single ticket *before* any Compose work, so there is no dual-DI-graph period, and accept the larger cost rather than inject ViewModels through the existing graph.

## Considered Options

- `@ViewModelInject` (Android Support injection for ViewModels) on the existing graph: rejected — every new screen would use ViewModels while the old graph stayed hand-rolled, leaving two injection styles in the app permanently.

## Consequences

- `App.kt` loses `HasAndroidInjector` and the `DaggerAppComponent.builder()` call. `logUndeliverable`, the deliberate `UndeliverableException` handler, is unrelated to DI and survives.
- The Hilt ticket touches ~40 modules and ~30 entry points and blocks all Compose work; nothing composable lands until it merges.
- Old `@Reusable` bindings (activity/fragment subcomponent scope) become `@Singleton` in the Hilt graph; every affected impl was verified stateless, so the wider lifetime is behaviour-neutral.