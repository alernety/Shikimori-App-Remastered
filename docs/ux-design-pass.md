# Whole-app design pass — trail

Goal: Material You design/UX pass over the whole app. Text easily readable everywhere,
UX easy to follow. Verified visually on emulator-5554 (API 36). Separate branch
`ux/whole-app-design-pass`; merge only after explicit owner approval.

## Definition of done

1. Every user-facing screen audited (6 slices) with findings triaged.
2. Every accepted finding fixed or recorded here as declined with a reason.
3. Gates green at final HEAD: `assembleDebug`, unit tests, `tools/lint_comments.py`.
4. Before/after emulator screenshots for changed screens (local trail dir
   `%TEMP%/ux-trail/{baseline,after}`).
5. Branch unmerged until owner says so.

## Baseline

- Branch point: master `595af18f`. APK: debug build of that commit, installed on emulator-5554.
- 17 baseline screenshots (light Default + AMOLED dark), listed in `%TEMP%/ux-trail/baseline/`.
- Known baseline observations: Lists tab empty for guest with no empty state;
  Profile/bottom-nav strings English on a ru-locale device (localization gap, out of scope).

## Audit slices

| Slice | Scope | Status |
| --- | --- | --- |
| AuditShell | main, bottom, more, settings, auth, splash, update, base, common | delivered, 11 findings |
| AuditCatalog | anime, manga, search, series, similar, chronology, calendar, favorites, rates | pending |
| AuditDetail | details, character, person, user, userhistory, screenshots | pending |
| AuditPlayer | player web + embedded | pending |
| AuditSocial | forum, topic, clubs, friends | pending |
| AuditFoundation | theme resources + ThemeExtensions | pending |

## Findings and decisions

Format: `SEV finding — verdict (fix/decline/defer) — reason`.

### AuditShell

- H bottom-nav insets applied twice (MainActivity.kt:101 + fixed 56dp bar) — fix
- M night theme only via undiscoverable long-press (ThemePreference.kt:56) — decline: hint text exists on screen ("Зажмите тему…"); redesign deferred to appearance-screen unit if audit confirms
- M guest profile keeps recycled avatar (MoreProfileAdapterDelegate.kt:48) — fix
- M view_empty button loses M3 shape/state (view_empty.xml:37) — fix
- M `?colorAccent` on spinners resolves to legacy AppCompat accent (activity_auth.xml:19, layout_progress.xml:14) — fix
- M hosting error hint hardcoded #ef5350 below AA (HostingFilterFragment.kt:158) — fix
- M navbarDivider dead child, no bar separator (layout_bottom_bar.xml:15) — fix with inset unit
- M ascent swatches 40dp < 48dp (view_ascent_preference.xml:37) — fix
- L backup/donation icons 40dp + 10sp labels — fix
- L bottom sheets use M2 theme + rate-dialog bg (BaseBottomSheetDialogFragment.kt:43) — fix
- L SettingsActivity unthemed, stale colors after theme save (SettingsActivity.kt:28) — fix

## Landed units

(none yet)