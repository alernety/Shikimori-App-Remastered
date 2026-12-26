# Compose icons are plain vectors; state visuals come from shared mappers, not shape drawables

The XML UI encoded per-state visuals in `<shape>` and StateListDrawable resources — per-status `background_rate_item_menu_*` shapes, `selector_bottom_nav_*` icon pairs. Compose's `painterResource` loads only vectors and bitmaps, so migrated screens use plain vector drawables and express state in Compose instead: `Icon` tint parameters, `selectedIconColor`/`selectedBackgroundColor` mappers, `Brush`/`shape` modifiers. Each domain enum gets one shared icon mapper — `rateStatusIcon(RateStatus)` in `ui/details/RateEditDialog.kt` — and every surface (details dialogs, edit sheet, lists drawer, lists rows) resolves status icons through it.

## Considered Options

- Wrap the XML drawables in `AndroidView`: rejected — keeps the View pipeline alive inside migrated screens, exactly what ADR-0014's delete-per-feature removes.
- Per-screen icon mappers: rejected — icons drift between surfaces; one shared mapper is the single source of truth for what each status looks like.

## Consequences

- Shape/selector drawables are deleted with each feature migration (e.g. `selector_bottom_nav_*` in 1475d57d); nothing renders them anymore.
- Icon colour follows the Compose theme and the status mappers (ADR-0009), not per-theme drawable variants.