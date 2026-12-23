# Compose UI tests run under Robolectric, not instrumented

Compose UI testing normally means `createComposeRule` on an emulator. CI (`.github/workflows/ci.yml`) runs only `tools/lint_comments.py`, `assembleDebug` and `testDebugUnitTest` — no emulator and no instrumented tests. So Compose UI tests run under Robolectric inside `testDebugUnitTest`, which puts them in the existing CI pipeline instead of becoming dead code.

## Considered Options

- Instrumented Compose tests under `androidTest`: rejected — CI has no emulator, so they would never run.
- ViewModel-only testing with no Compose UI tests: rejected — leaves the UI layer, which is exactly what the migration rewrites, uncovered.

## Consequences

- Robolectric and the Compose UI-test artifacts join `testDebugUnitTest`.
- The seven existing `androidTest` files (Room DAO tests plus `ThemeMigrationTest`) stay instrumented and stay out of CI.