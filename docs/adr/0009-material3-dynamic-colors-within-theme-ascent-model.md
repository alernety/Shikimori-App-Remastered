# Material 3 + dynamic colors within the existing Theme/Ascent model

The app is migrating from Material 2 to Material 3 with wallpaper-derived dynamic colors (API 31+). Material's standard model is system-driven light/dark with no manual override; we deliberately keep the app's existing user-facing model instead: Theme (Default/Dark/Amoled, with the night-hours auto-switch) and the Ascent accent picker. Dynamic colors map onto the Theme model — Default gets the dynamic light palette, Dark the dynamic dark palette, Amoled stays pure black with the dynamic accent — and an explicit Ascent pick always overrides the wallpaper palette; a new "Auto" Ascent entry (the default when unset) means dynamic on 31+ and a static palette seeded from brand orange `#ff7043` below 31.

## Considered Options

- Replace Theme with standard system Light/Dark/System and drop the time-window auto-switch: rejected — breaks every existing user setting and removes a feature users rely on.
- Let dynamic colors always win over Ascent (retire Ascent): rejected — user intent should beat wallpaper.
- Keep M2 look and only tint it: rejected — no consistent design language with M3 components.

## Consequences

- The runtime theme-switching path (per-Theme style application, Ascent overlay) survives the migration and must now also apply or skip the dynamic overlay per resolution rules.
- Below API 31 the app shows a seeded static M3 palette, not today's exact colors — two visual languages across Android versions is accepted deliberately.
- Content-encoding colors (rate colors, topic colors) and the immersive Player/Screenshots themes stay static and out of the dynamic system.
