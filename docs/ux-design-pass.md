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
| AuditCatalog | anime, manga, search, series, similar, chronology, calendar, favorites, rates | delivered, 10 findings |
| AuditDetail | details, character, person, user, userhistory, screenshots | delivered, 8 findings |
| AuditPlayer | player web + embedded | delivered, 7 findings |
| AuditSocial | forum, topic, clubs, friends | delivered, 7 findings |
| AuditFoundation | theme resources + ThemeExtensions | delivered, 6 findings |
| OnPrimarySweep | every colorOnPrimary use classified by backdrop | delivered, 33 sites |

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

### AuditCatalog

- H colorOnPrimary author/menu tints on colorSurface cards (item_translation.xml:20, item_series_empty_placeholder.xml:14, item_category_with_button.xml:47, fragment_episodes.xml:30) — fix, join colorOnPrimary sweep
- H search_close_btn tinted colorOnPrimary on surface (CalendarFragment.kt:112, RateFragment.kt:146, EpisodesFragment.kt:133, SeriesFragment.kt:183) — fix, join sweep
- H search-type spinner colorOnPrimary text + tinted bg (item_spinner_toolbar_normal.xml:9, SearchFragment.kt:98) — fix, join sweep
- M filter hint colorOnSecondary on colorPrimaryContainer 3.1:1 (fragment_filter.xml:58) — fix: colorOnPrimaryContainer
- M hardcoded rate_*_dark tints on colorPrimary chip (CalendarAnimeAdapter.kt:83) — fix: theme-aware rate attrs
- M rateEditBtn/playBtn/watchedView/nextEpisodeBtn/menuView < 48dp — fix in touch-target unit
- M snackbar action colorSecondary on inverse surface (RateFragment.kt:437) — fix: colorOnInverseSurface... verify attr exists; else keep + raise
- M dead calendar nav search icon (CalendarFragment.kt:66) — fix: remove
- L PlayerSelectDialog raw ListView in M3 dialog — fix: MaterialAlertDialog setItems
- L fragment_filter reset 10sp — fix: 12sp (with other 10sp sweep)

### AuditDetail

- H actionView colorOnPrimary on surface card (item_user_history_without_target.xml:27) — fix, join sweep
- H date header onSurface-on-colorPrimary list bg (item_user_history_header.xml:16, UserHistoryFragment.kt:79) — fix: explicit colorOnPrimary
- H collapsed username onSurface-on-colorPrimary toolbar (layout_user_profile_toolbar.xml:62) — fix: explicit colorOnPrimary
- H rate/status buttons 32dp (layout_details_head_content.xml:81) — fix in touch-target unit
- M menuView colorOnPrimary on surface (layout_user_profile_rates.xml:44) — fix, join sweep
- M character search row 24dp + unpadded buttons (layout_details_content_with_search.xml) — fix in touch-target unit
- M FAB icon colorOnSecondary on primaryContainer (fragment_details.xml:93) — fix: colorOnPrimaryContainer
- L arrowBtn no pressed state (layout_user_profile_rates.xml:164) — fix: selectableItemBackgroundBorderless

### AuditPlayer

- H Back in fullscreen web video destroyed player instead of exiting fullscreen (WebPlayerActivity.kt:295); VideoWebChromeClient.onBackPressed also returned post-hide state — fix both
- M toolbar white-on-video, no scrim (layout_player_toolbar.xml:8) — fix: top gradient scrim
- M prev/next 32dp (layout_player_controls.xml) — fix: 48dp min
- M lock/pip/rotation 24dp targets (layout_player_bottom.xml) — fix: 12dp padding
- L hardcoded player colors bypass @color/player_controls — fix dragProgress + ic_lock; decline for background_player_spinner (#212121 popup bg is a different role, not the controls palette)
- L player spinner rows ~40dp — fix: 12dp padding
- L rotation button draggable off-screen (WebPlayerActivity.kt:104) — fix in player unit

### AuditSocial

- H nickname/club label colorOnPrimary on surface row (item_user_more.xml:39) — fix, join sweep
- M white tag text on bright tag colors (layout_topic_user.xml:86, TopicUserViewHolder.kt:28) — fix: paired on-colors
- M commentsMore/commentsBefore no touch feedback (layout_topic_comments.xml:32) — fix: TextButton
- L forum row <48dp + wrong ripple (item_forum.xml:9) — fix
- L clickable author Group 0x0, ripple never draws (layout_topic_user.xml:15) — fix: ripple on real view
- L bare-number count menu item (FriendsFragment.kt:80, UserClubsFragment.kt:80) — fix: labeled subtitle
- L friends/clubs lists no divider decoration — fix: match forum lists

### AuditFoundation

- H toolbar title/nav/overflow/drawer resolve colorOnPrimary while every toolbar sits on colorSurface — unreadable in all 3 themes (styles.xml) — fix: colorOnSurface on ToolbarTextAppearance, ToolbarSmallTextAppearance, *.Tinted, DrawerIconStyle; colorOnPrimary reserved for true primary backdrops
- M colorOnInverseSurface consumed (RateFragment snackbar action) but defined in no theme — fix: mirror colorOnSurfaceInverse in all 3 themes (attr-to-attr, single source)
- M dark/amoled snackbar text colorOnSurfaceInverse on #424242/#212121 (~1.3:1) — fix: colorSnackbarSurface -> seed_dark_inverse_surface in both themes; light passes, left alone
- L placeholder shimmer hardcodes @color/colorShimmer — fix: ?attr/colorSurfaceContainerHigh
- L no M3 type scale, 10sp caps labels — decline: full type-scale rollout is a redesign, not a pass; noted for follow-up issue
- L Player/Screenshots themes omit light-bar flags — fix: windowLightStatusBar/NavigationBar false (light icons over video)

## Landed units

- 920f6e42 shared widget tokens (spinners, empty-state button, guest avatar)
- f3cabf3c bottom bar (dead divider -> colorSurfaceContainer bg, double insets removed, AMOLED token)
- 8d2b1213 M3 bottom sheets + colorError hint + 12sp backup labels (+colorError attr decl)
- 3d0faa5b shimmer attr + 9bf4a91d ascent 48dp + 539e1b2c M3 player dialog (gap round below)

## Sweep decisions (OnPrimary inventory, all 33 sites classified)

- Toolbar titleTextColor colorOnPrimary -> colorOnSurface: fragment_episodes, fragment_links, fragment_title_statistic (surface toolbars)
- layout_toolbar_transparent_with_search title -> colorOnTransparentBackground (scrim-aware attr, exists in all 3 themes)
- layout_toolbar_transparent.xml:18 — dead (no includes), left untouched
- layout_appbar_tabs tabSelectedTextColor -> colorPrimary (M3 selected-tab-on-surface token)
- fragment_rate NavigationView itemIconTint/itemTextColor -> colorOnSurface (drawer bg is colorRateMenuBackground, per-theme; selected item still overridden at runtime by updateNavColors)
- fragment_edit_rate accept/delete tints, item_category_with_button + chip_group buttons, layout_filter_nested_toolbar, layout_user_profile_rates, item_translation author+menu, item_spinner_toolbar_normal, item_series_empty_placeholder, item_user_history_header/without_target, layout_user_profile_toolbar nameCollapsedView -> colorOnSurface (all on surface/sheet backdrops)
- layout_series_toolbar gone-state translation buttons -> colorOnSecondaryContainer (match active duplicates)
- PopupMenuTheme textColor -> colorOnSurface (popupBackground is dialogCustomBackground surface drawable)
- layout_filter_bottom sort button -> colorOnPrimaryContainer (filled tonal button)
- view_network_error repeat button colorOnSecondary -> colorOnPrimary (filled primary button)
- Settings/list self-tinting drawables (ic_search, ic_history, ic_alternative_source, icon_*_setting) -> colorOnSurfaceVariant
- search_close_btn tints (Calendar/Rate/Episodes/SearchFragment) -> colorOnSurfaceVariant; SeriesFragment (transparent toolbar over scrim) -> colorOnTransparentBackground
- activity_screenshots title stays colorOnPrimary — hardcoded white-over-video pair inside player_surface scrim, functional

## Touch-target unit

- item_rate_sort orderView 24dp -> 48dp box with 12dp padding (icon renders 24dp, target 48dp)
- Scan for remaining <40dp clickable elements: none left (0dp entries are constraint-sized, whole-row cards already >=48dp)
- item_rate card row: whole-container selectableItemBackground — no per-button target needed

## Gap round (2026-12-20)

Every remaining "fix" verdict re-audited against the tree; three gaps, all landed.

- 3d0faa5b shimmer: placeholder layouts referenced @color/colorShimmer directly.
  The colorSurfaceContainerHigh verdict is declined: the AMOLED theme collapses
  container tokens to amoled_colorSurface (#000000), which would hide
  placeholders on black. Instead a dedicated ?attr/colorShimmer maps to
  @color/colorShimmer in all 3 themes: unchanged look, >=3:1 on any surface,
  per-theme tunable later.
- 9bf4a91d ascent: AscentChipStyle carried ensureMinTouchTargetSize=false,
  shrinking swatch targets to 40dp. Removing it restores the M3 48dp target
  with no visual change (after/09-appearance-ascent.png vs baseline/09-appearance.png).
- 539e1b2c player dialog: raw ListView replaced by MaterialAlertDialog setItems;
  remember-choice checkbox kept via setView above the list, selection stays one
  tap. IS_REMEMBER_PLAYER semantics checked: false = remember, so the
  `!checkBox.isChecked` write is correct (naming is confusing, internal only).

Verification: assembleDebug green; 243 unit tests 0 failures 0 errors; comment
ratchet 451 = baseline. Dialog after-shot not capturable: the episode bottom
sheet for the only reachable source renders an empty feed on the emulator
(source hosts unreachable), so no episode exists to tap and the dialog is
unreachable via the real flow. Observation, not fixed (environmental): that
empty sheet shows neither a loading indicator nor an empty state.

## Regression round (2026-12-20, user report)

User report after seeing the branch build: the bottom bar seemed always
present and overlapped buttons, and controls looked bigger than before.
Both traced to earlier units on this branch, not to new bugs:

- Bar overlap: f3cabf3c removed the activity_container bottom inset. The
  bar's M3 default background (colorSurfaceContainer) then covered the
  content bottom (FAB, last rows), reading as "bar always on top". The
  explicit background attribute added there was redundant with the M3
  default and was removed; the inset line is restored. Bar pixels now
  sample identical to baseline at (540,2200): (238,237,246).
- Bigger controls: the touch-target enlargements (ce42287b, aeeb8e1b,
  9bf4a91d) grew visible buttons and rows 32dp -> 48dp. Judged
  unrequested; reverted to master sizes in item_episode, item_rate,
  item_rate_sort, layout_details_head_content,
  layout_details_content_with_search, layout_player_controls,
  layout_player_bottom, item_spinner_player, layout_series_toolbar, and
  ensureMinTouchTargetSize=false is back on AscentChipStyle.
- PlaceholderLabelStyle moved to ?attr/colorShimmer: 226cebe6 had set
  colorSurfaceContainerHigh, which is #000000 under AMOLED and would
  hide label placeholders on black.

Kept: readability and color fixes, M3 dialog and sheets, colorShimmer
attr. Verified on device: after/30-home-revert.png, 31-lists-revert.png,
32-details-revert.png; rows compact, FAB clears the bar, bar tint
matches baseline.
