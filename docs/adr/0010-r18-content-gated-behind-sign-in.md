# 0010 — R18 content is gated on sign-in at the settings source

Status: accepted (2026-12-18)

## Context

Listings must hide R+/RX titles while signed out. `SettingsSource.allowR18Content`
is read by `SearchQueryBuilderImpl` (sets the CENSORED search param) and
`FilterSourceImpl` (filters rating/genre options). The settings UI already hides
the R18 toggle while signed out, but hiding the toggle leaves a stored `true` in
force: a user who enabled r18 and then signed out kept seeing r18 content.

## Decision

Gate the value, not the readers: `SettingsSourceImpl.allowR18Content` reports
false whenever `UserSource.getUserId()` is `Constants.NO_ID`, whatever is
stored. The setter still writes the stored choice through unchanged, so signing
back in restores it. Ported from the kotoshii fork, commit `4fe10c86`.

## Consequences

- New readers of `allowR18Content` inherit the gate; none has to check sign-in
  state itself.
- Signing out hides R+ content immediately, even with the toggle stored on;
  signing in restores the stored choice.
- While signed out the toggle is hidden, so there is no UI to change the stored
  value.