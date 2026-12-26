# Search cards keep text readable over arbitrary posters with a fixed gradient scrim

Search results are posters of arbitrary brightness and hue, so text over them cannot rely on theme colours. `SearchItemCard` renders the poster full-bleed (0.7 aspect ratio), overlays a vertical gradient scrim — transparent to 45% of the height, then black at 45%→85% alpha toward the bottom — and sets the title in white (`titleSmall`, max two lines) with a meta row beneath: type label left, episode/chapter count right, both `labelSmall` at 75% white.

## Considered Options

- Text shadow/outline: rejected — unreliable over bright posters; contrast still collapses on white artwork.
- Blur behind the text: rejected — per-item render cost inside a scrolling grid.
- A solid band under the poster: rejected — hides the artwork and breaks the card's image-first look.

## Consequences

- Readability is poster-independent and theme-independent: fixed black scrim plus white text reads the same in light, dark and Amoled.
- The meta row carries the type (TV, manga…) and the progress count as separate ends of one row, so neither is lost when the other is absent.