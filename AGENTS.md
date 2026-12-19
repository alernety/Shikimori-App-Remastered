# Shikimori App Remastered — Agent Guide

Android app: single `:app` module. Kotlin, MVP (Moxy), Dagger, RxJava 2, Retrofit + Apollo GraphQL, Room, Glide, ExoPlayer, Firebase. Versions live in `dependencies.gradle` and the Gradle wrapper — read them there.

## Build & checks

```bash
./gradlew assembleDebug        # debug APK (app-debug.apk; .debug appId suffix, -SNAPSHOT version suffix)
./gradlew assembleRelease      # release APK — minified+shrunk; unsigned without a keystore
./gradlew testDebugUnitTest    # unit tests: JUnit 5, MockK, Turbine, MockWebServer
python3 tools/lint_comments.py # comment ratchet: comment count must stay <= .comment-ratchet baseline
```

- Java 17 source/target; ViewBinding enabled.
- Annotation processors: KSP for Dagger, Room, Glide; kapt for the Moxy compiler.
- No formatter or linter is configured (no ktlint/detekt/spotless): match existing code style, 4-space indent.

## Secrets

All API keys/tokens are committed in `gradle.properties` on purpose — CI overrides each one only when the matching GitHub secret is set. They reach code as `BuildConfig` fields injected in `app/build.gradle` (`buildTypes.configureEach` reads Groovy project properties directly, not env vars). `google-services.json` is committed too.

## Architecture

- `presentation/view/` — Activities & Fragments (Moxy views), injected via `AndroidInjection.inject(this)`; `presentation/presenter/` — `BasePresenter` subclasses: `onFirstViewAttach()` calls the abstract `initData()`; re-attach hook is `onViewReattached()`.
- `di/` — Dagger modules in Java: `@ContributesAndroidInjector` per feature/activity/fragment, custom scopes (e.g. `BottomChildScope`); presenters provided per-feature.
- `entity/<feature>/` — by-feature domain model (each with a `data/` sub-package); `data/` — Retrofit APIs, Room DAOs, SharedPrefs, repositories; `domain/` — interactors.
- Navigation: Cicerone `Router`, held by presenters. Async: RxJava 2. DB: Room with the RxJava2 adapter; schemas in `app/schemas`.
- GraphQL: Apollo 5 — its RxJava2 support is gone, so the coroutines API is wrapped manually; the bridge is documented in `docs/adr/0001-apollo-rxjava2-bridge.md`.
- Top-level `storio-*` dirs are pre-Room-migration dead code, excluded from `settings.gradle` — leave them alone.
- `libs/` holds legacy prebuilt aars/jars. The only live reference is drawer-behavior, used as source (`com.infideap.drawerbehavior.AdvanceDrawerLayout`) with its AAR dependency commented out in `app/build.gradle`.

## CI

- `ci.yml` — push/PR to `master` + manual: comment ratchet, debug build, unit tests, APK artifact.
- `release.yml` — tag `v*.*.*` without a pre-release suffix + manual: release build, signing via `KEYSTORE_*` secrets, GitHub Release with the APK.
- `chmod +x gradlew` first — checkout doesn't preserve the exec bit.
- `android-actions/setup-android` is required; `setup-java` alone doesn't install the Android SDK.
- Secrets append to `gradle.properties` only when set, so the committed values act as fallback.

## Agent docs

- Filing or triaging issues → issues live in the `alernety/Shikimori-App-Remastered` fork (`gh` is pinned there; upstream `gnoemes/…` is read-only). Conventions: `docs/agents/issue-tracker.md`.
- Triage labels (five canonical) → `docs/agents/triage-labels.md`.
- Domain terms & decisions → root `GLOSSARY.md` + `docs/adr/`; workflow: `docs/agents/domain.md`.