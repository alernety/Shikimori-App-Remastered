# 0007 — Player payload contract

Status: accepted (2026-12-15)

## Context

The app has three playback paths: embedded player, web player, and
external players chosen by the user.

## Decision

- Only the **embedded player** can process an object payload
  (`TranslationVideo`); web and external players receive URLs only.
  `SeriesPresenter.openVideo` routes accordingly.
- `WebPlayerActivity`: while waiting for a long-press gesture, move
  events are consumed so the view is not cancelled by the gesture
  detector.

## Consequences

- Adding a new player type requires deciding its payload form up front.
- Do not pass `TranslationVideo` objects to web/external players.
