# Shikimori App

An Android client for the Shikimori anime/manga catalog and community: browsing titles, tracking personal watch progress, and participating in forums and clubs.

## Language

### Catalog

**Anime**:
A Japanese animated work in the Shikimori catalog.
_Avoid_: Show, series (see Franchise)

**Manga**:
A printed Japanese narrative work in the Shikimori catalog.
_Avoid_: Book, comic

**Ranobe**:
A light novel — manga-type content distinguished by Shikimori's ranobe flag. Rates on ranobe carry the RANOBE kind, not MANGA.
_Avoid_: Light novel, novel

### Rates

**Rate**:
A user's personalized entry for one anime or manga: status, score, progress, and optional review text.
_Avoid_: User rate, entry, review (a review is a forum Topic kind)

**Rate Status**:
The user's progress state for a title: watching, planned, rewatching, completed, on hold, dropped.
_Avoid_: State, phase, stage

**Pinned Rate**:
A saved bookmark of a filtered rate-list view, identified by content type and rate status.
_Avoid_: Pin, bookmark

**Score**:
The user's numeric rating recorded on a rate.
_Avoid_: Rating (reserved for Age Rating)

**Age Rating**:
Shikimori's content-maturity label for a title (none, g, pg, pg-13, r, r+, rx).
_Avoid_: Rating, score

**Progress**:
How much of a title the user has consumed: episodes for anime, chapters/volumes for manga. Recorded on the rate.
_Avoid_: Count, episodes (too narrow)

### Feed & Calendar

**Chronology**:
The user's timeline of recent rate activity, optionally expanded to related linked content.
_Avoid_: Feed, timeline, history (user history is a different view)

**Calendar**:
The upcoming episode-airing schedule for anime the user is watching.
_Avoid_: Schedule, airing list

### Social

**Forum**:
A discussion section on Shikimori, typed by forum type (news, anime-and-manga, clubs, reviews…).
_Avoid_: Section, board

**Topic**:
A forum thread, typed by what it is about (anime, manga, club, review…).
_Avoid_: Post, thread

**Club**:
A user community on Shikimori with its own topics and comment policy.
_Avoid_: Group, community

**Comment**:
A reply attached to a topic or club page.
_Avoid_: Reply, response

**Message**:
A private conversation between two users.
_Avoid_: PM, chat, direct message

**Favorites**:
Content a user has marked as favorite: anime, manga, characters, people, mangakas, seiyu, or producers.
_Avoid_: Bookmark, wishlist

### Relations

**Franchise**:
A graph of related titles connected by relations — sequels, prequels, side stories.
_Avoid_: Series (reserved for the episode-sync feature), franchise tree

**Relation**:
A typed edge between two titles: sequel, prequel, side story, full story, summary, parent story, alternative setting, alternative version, or other.
_Avoid_: Link, connection

**Sync**:
Pushing locally detected progress (e.g. a newly aired episode) into the user's server-side rate. Sync applies only to the authenticated user's own rates.
_Avoid_: Update, refresh
### Design & Appearance

**Theme**:
The user's chosen appearance of the app: Default (light), Dark, or Amoled (pure-black surfaces). May switch automatically during configured night hours.
_Avoid_: Mode, style, skin

**Ascent**:
The user's chosen accent color, from a fixed palette, tinting interactive elements app-wide.
_Avoid_: Accent, accent color, highlight, tint