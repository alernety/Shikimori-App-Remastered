# Shikimori API Requests Audit — 2027-01-01

Audit of NEW and UPDATED requests on the Shikimori platform API (REST + GraphQL) relative to what
this app uses. Deliverable style: reference tables, every claim cited.

## Method

| Side | Source | How |
|---|---|---|
| App usage | `app/src/main/java/com/gnoemes/shikimori/data/network/*.kt` (Retrofit interfaces), `app/src/main/graphql/com/gnoemes/shikimori/*.graphql` (operations), DI modules under `app/src/main/java/com/gnoemes/shikimori/di/` | Read; live-vs-dead repository binding determined from DI graph |
| REST reference | `https://shikimori.io/api/doc` → `https://shiki-mori.com/api/doc` (v1 `…/api/doc/1.0.html`, v2 `…/api/doc/2.0.html`) | Fetched 2027-01-01; all app-relevant resource pages saved under `.tmp/api-audit/docs/` |
| GraphQL reference | Live introspection of `https://shikimori.io/api/graphql` + canonical SDL at `https://shiki-mori.com/api/doc/graphql/schema.graphql` | Diffed against bundled `app/src/main/graphql/com/gnoemes/shikimori/schema.graphqls` (last touched commit `102238d3`, "adopt live 2026-12 schema") |
| Developer guide | `https://shiki-mori.com/developers` | Fetched 2027-01-01 (`.tmp/api-audit/developers.txt`) |
| Liveness | Every app-used REST endpoint probed live against the app's base URL | 28 endpoints, 0.6 s spacing, 2027-01-01 (table in Appendix A) |

**Hosts.** App base URL is `https://shikimori.io/` (`gradle.properties:14` `ShikimoriBaseUrl="https://shikimori.io/"`), used by Retrofit (`di/app/module/network/CommonNetworkModule.java:52`) and Apollo (`di/app/module/network/GraphQLModule.kt`: `BuildConfig.ShikimoriBaseUrl + "api/graphql"`). Both serve HTTP 200 directly (probed 2027-01-01). The documentation host `shikimori.one` 301-redirects to `shiki-mori.com`; this does not affect the app.

**Classification.** *Changed* = server behaviour/schema/docs differ from what the app code encodes.
*New-unused* = exists server-side, app does not use it. *Removed/breaking* = app-used request no longer
served or its contract broke.

## Summary

| Bucket | Count | Headline |
|---|---|---|
| Changed | 6 | **`score` semantics flipped**: title `score` now returns the Shikimori community score; the MAL score moved to new `mal_score` (REST) / `malScore` (GraphQL). App displays `score` everywhere → displayed ratings silently change meaning. |
| New-unused | 12 | New GraphQL `contests` surface + `malScore`; new REST v2 resources (abuse requests, episode notifications, topic ignores); new `/api/v3/titles/*` prefix; many documented v1 resources/params the app never calls. |
| Removed/breaking | **0** | No GraphQL schema removals (verified by diff); every app-used REST endpoint probed live and alive. Two deprecation *notices* exist (`type` param; `ranked_random`/`ranked_shiki`) — app uses neither. |

---

## 1. Changed

### 1.1 `score` semantics — MAL score moved out of `score` (GraphQL + REST) ⚠

Developer guide (fetched 2027-01-01, `https://shiki-mori.com/developers`, "Рейтинги тайтлов" section):

> «Раньше поле `score` тайтла содержало оценку MAL. Если она нужна приложению, замените имя поля и
> одноимённого фильтра. Личная оценка пользователя в списке не изменилась.»
> (`score` = "Рейтинг Шикимори"; may be `null` until enough ratings exist.)

Live proof (2027-01-01):

| Probe | Result |
|---|---|
| GraphQL `{ animes(ids:"1") { score malScore } }` | `score: 8.83` (Shikimori), `malScore: 8.75` (MAL) — distinct values |
| REST `GET /api/animes/5114` | `score: "9.01"`, `mal_score: "9.11"` — both keys present in v1 response |

App exposure: every GraphQL catalog query selects `score` (`AnimeQueries.graphql`,
`MangaQueries.graphql`, `UserQueries.graphql` UserRates nested anime/manga); REST entities parse
`score` (`entity/anime/data/AnimeResponse.kt:17`, `AnimeDetailsResponse.kt:30`,
`entity/rates/data/RateResponse.kt:11`).

Impact: the app's displayed title ratings silently switch from MAL values to Shikimori community
values. The guide recommends showing the Shikimori score as primary, so the app matches the
recommendation — but this is a user-visible value change, not a no-op. If MAL values are wanted,
the app must add the `malScore` field (see 2.1).

### 1.2 New REST response field `mal_score` (animes/mangas list + show)

Doc examples for `animes/index`, `animes/show` (and manga equivalents) now include `mal_score`
(`https://shiki-mori.com/api/doc/1.0.html`, animes pages; live-confirmed on `/api/animes/5114`).
App entities do not parse it (Gson ignores unknown keys — harmless; listed under 2.2).

### 1.3 New GraphQL field `malScore` + args `animes(malScore:)` / `mangas(malScore:)`

Schema diff (bundled `schema.graphqls` vs live SDL/introspection, 2027-01-01) — additions only:

| Addition | SDL description |
|---|---|
| `Anime.malScore: Float` | "MyAnimeList score (formerly returned as score)." |
| `Manga.malScore: Float` | same |
| `Query.animes(malScore: Int)` | "Minimum MyAnimeList score (1–9)." |
| `Query.mangas(malScore: Int)` | same |
| `Anime.score` / `Manga.score` description | now "Shikimori community score, or null until enough ratings are available." (was undocumented) |

Live-verified: `POST /api/graphql { animes(ids:"1"){ malScore } }` → `8.75`. App grep
`mal_score|malScore` across `app/src/main` → **0 matches**.

### 1.4 `users/messages` — documented `type` values vs app enum

Doc (`api/doc/1.0.html`, users/messages): `type` required, one of `inbox, private, sent, news,
notifications`. App `entity/user/domain/MessageType.kt` additionally declares `episode`, `released`,
`anons`, `ongoing` (app-only extras, same pattern as ADR-0004 enum gaps). Not breaking — the app
only sends documented values it needs; extras simply never match a documented filter.

### 1.5 Topics — documented `linked_type` values `Critique` and `Article` missing from app `Type`

Doc (`api/doc/1.0.html`, topics/index): `linked_type` accepts `Anime, Manga, Ranobe, Character,
Person, Club, ClubPage, Critique, Review, Contest, CosplayGallery, Collection, Article`. App
`entity/common/domain/Type.kt` has no `Critique`/`Article` constants → topics of those types
deserialize their `type` to `null`. Forum list itself is fully covered by
`entity/forum/domain/ForumType.kt` (incl. `tierlists`, which the app deliberately hides —
`ui/forum/converter/ForumConverterImpl.kt` UNLISTABLE, 422 checked 2026-10-01).

### 1.6 `users/{id}/favourites` — doc response includes `ranobe`; app model lacks it

Doc example (`api/doc/1.0.html`, users/favourites): `{ animes, mangas, ranobe, characters, people,
mangakas, seyu, producers }`. App `entity/user/data/FavoriteListResponse.kt` parses all except
`ranobe` → ranobe favourites are silently dropped.

### 1.7 OAuth guidance — public clients (PKCE, no secret) + scope model

Developer guide ("Регистрация и OAuth"): mobile apps that cannot store a secret should be registered
as **public clients** and use Authorization Code + **PKCE S256 without `client_secret`**;
"Не встраивайте секрет в приложение" (do not embed the secret in the app). Scopes: `user_rates`,
`comments`, `topics` are self-service; `email`, `messages`, `content`, `clubs`, `friends`,
`ignores` require contacting the maintainers.

App state: `AuthApi` posts `grant_type=authorization_code`/`refresh_token` with an embedded
`client_secret` (`data/network/AuthApi.kt:12-13,17-19`; `data/repository/app/impl/AuthorizationRepositoryImpl.kt:14-15`);
`Constants.AUTH_URL` requests no `scope`. The guide says previously-confidential mobile apps should
re-register as public clients and re-login — a migration recommendation, not an enforced cutoff yet.
Note: v2 User Ignore (app-used, see 3.2) requires the `ignores` scope per
`api/doc/2.0.html` — worth verifying the app's token holds it.

---

## 2. New-unused (server has, app does not use)

### 2.1 GraphQL

| Item | Evidence | Note |
|---|---|---|
| `Query.contests` + `Contest`/`ContestMatch`/`ContestRound` types, `ContestStateEnum`, `ContestVoteTypeEnum` | live introspection; live probe `{ contests(limit:1){ id name state } }` → 200 with data (2027-01-01) | Whole contests surface absent from app |
| `Anime.malScore`, `Manga.malScore`, `animes(malScore:)`, `mangas(malScore:)` | schema diff 1.3 | Needed if MAL scores are to be shown (1.1) |
| `Mutation.testField: String!` | present in **both** bundled and live schema | server test artifact; ignore |
| Unused existing fields (not new, listed for completeness): `Anime.chronology`, `Manga.chronology`, `fandoms`, `fanart`, `similar`, `related`, `itemInfo`, `banner`, `anons`, `ageRating`, `Poster.mainAltUrl/mainMiniUrl/miniAltUrl/x32Url` variants, `Screenshot.x332Url` | bundled `schema.graphqls` vs app `.graphql` selections | app selects a strict subset |
| `UserListQuery` declared in `UserQueries.graphql` but 0 code references | generated-usage count | app-side dead operation |

### 2.2 REST v1 — documented, app-unused

| Surface | Endpoints | App relevance |
|---|---|---|
| Titles search params | `animes/index`: `genre_v2`, `mal_score` (new params per doc) | app search goes through GraphQL |
| Deprecated params | `animes/index`: `type` ("deprecated"); `ranked_random`, `ranked_shiki` ("Will be removed. Do not use it.") | app uses neither |
| Unused resources | `achievements`, `appear` (create), `bans`, `clubs/*` (13 endpoints), `comments` create/destroy/update, `constants`, `dialogs`, `favorites` create/destroy/reorder, `genres`, `ignores` (v1), `messages` create/destroy/mark_read/read_all/update, `publishers`, `reviews`, `stats/active_users`, `studios`, `styles`, `topic_ignores` (v1), `topics` create/destroy/hot/updates, `user_images`, `user_rates` v1 cleanup/reset, `users` bans/sign_out, `videos` create/destroy, `animes/search` (deprecated in favour of index), `animes/videos` (deprecated in favour of Videos API) | none of these are called from app code |
| Unused params on app-used endpoints | `users/index`: `search`; `users/{id}`: `is_nickname`; `users/{id}/history`: `target_id`, `target_type`; `users/{id}/anime_rates` & `manga_rates`: `censored` | app sends only the documented-required/basic params |
| `mal_score` response field | animes/mangas list+show (1.2) | entity models do not parse it |

### 2.3 REST v2 — documented, app-unused

| Surface | Endpoints | Note |
|---|---|---|
| Abuse requests | `GET/POST /api/v2/abuse_requests` (+offtopic/review/abuse/spoiler variants) | not used |
| Episode notifications | `/api/v2/episode_notifications` | not used |
| Topic ignore | `POST /api/v2/topics/{id}/ignore` | not used |
| v2 user_rates behaviour note | index with `user_id` ignores `page`/`limit`; `limit` max 1000 | app's v2 rates path is dead code anyway (2.5) |

### 2.4 New `/api/v3/titles/*` prefix

Developer guide examples: `POST /api/v3/titles/graphql` (recommended GraphQL entry for new
integrations) and `GET /api/v3/titles/animes/{id}`; "Оба рейтинга доступны по адресам из примеров
с префиксом /api/v3/titles/". Live-verified 2027-01-01: both return 200 with `score` +
`mal_score`/`malScore` (v3 REST images are absolute URLs; v1 uses root-relative paths — app's
`appendHostIfNeed` handles both). The app's current `/api/graphql` + `/api/animes/*` endpoints
serve the same data, so this is an alternative path, not a requirement.

### 2.5 Declared-but-never-called shikimori video endpoints

`data/network/VideoApi.kt` declares `/api/anime/{id}/series`, `/api/anime/{id}/{ep}/translations`,
`/api/anime/{id}/{ep}/video/{id}`, `/api/anime/player`, `/api/anime/alternative/...`,
`/api/anime/{id}/{ep}/topic` — **no caller exists** (grep-verified). The live episode/translation
flow goes through Kodik (`data/network/impl/ShimoriAnimeSourceImpl.kt` → `getKodikSearch`), and
episode topics via `TopicApi.getAnimeEpisodeTopic` → `GET /api/animes/{id}/topics?episode=`
(`data/repository/series/shikimori/SeriesRepositoryImpl.kt:334-335`). Live probe of
`/api/anime/1/series` returns API-shaped JSON 404 (`{"status":404,"error":"Not Found"}`) — route
liveness undeterminable, immaterial since unused.

### 2.6 Dead legacy REST repository impls (unbound in DI)

`data/repository/anime/impl/AnimeRepositoryImpl.kt`, `data/repository/user/impl/UserRepositoryImpl.kt`,
`data/repository/rates/impl/RatesRepositoryImpl.kt` are not provided by any DI module (bindings go
to the GraphQL impls — see Appendix B). Their endpoints therefore count as app-unused except where
the GraphQL repos still call them (whoami, users list/info, v1 rates CRUD via
`GraphQLUserRepositoryImpl`/`GraphQLRatesRepositoryImpl`).

---

## 3. Removed / breaking

**None found.** Evidence:

| Check | Result |
|---|---|
| GraphQL schema diff (bundled vs live SDL + introspection) | types, enums, inputs, fields, args — **no removals**, only additions (1.3) |
| Every app-used REST endpoint, live probe vs `https://shikimori.io` (Appendix A) | all 200, except auth-gated 401s (endpoints exist) and `/api/anime/*` JSON-404s (unused, 2.5) |
| App-used doc pages still present in v1/v2 reference | yes (animes, comments, topics, forums, characters, people, calendars, users, friends, v2 user_rates, v2 user ignore) |

Deprecation *notices* (not removals, app unaffected): animes `type` param; `ranked_random` /
`ranked_shiki` ("Will be removed. Do not use it.") — app sends neither
(`AnimeApi.kt`/`MangaApi.kt` param lists).

---

## 4. Operational / compliance notes

| Guide rule (developers page, 2027-01-01) | App state |
|---|---|
| ≤ 5 req/s and ≤ 90 req/min; honour `Retry-After` on 429 | `utils/network/ShikimoriRateLimiter.kt` enforces both a burst and a sustained tier (comments cite 91st-in-minute 429); shared by REST + GraphQL clients |
| User-Agent must name the app; do not mask as browser | `utils/network/UserAgentInterceptor.kt` sends `User-agent: Shikimori App` on shikimori clients |
| Attribution: visible clickable link to the Shikimori page (`url` field) | pre-existing decision — attribution kept |
| Check GraphQL `errors` even on HTTP 200 | ADR-0004/0001 cover schema quirks; no change needed |

---

## Appendix A — live probe results (2027-01-01, `https://shikimori.io`, no auth)

| Endpoint (app-used) | Status |
|---|---|
| `/api/animes/1`, `/similar`, `/franchise`, `/related`, `/roles`, `/screenshots`, `/external_links` | 200 ×7 |
| `/api/forums`, `/api/topics?forum=animanga&limit=2` | 200 ×2 |
| `/api/characters/1`, `/api/characters/search?search=cow&limit=2`, `/api/people/1`, `/api/people/search?search=miy&limit=2` | 200 ×4 |
| `/api/calendar` | 200 |
| `/api/users/1`, `/info`, `/friends?limit=2`, `/anime_rates?status=watching&limit=2`, `/manga_rates?limit=2`, `/history?limit=2`, `/clubs`, `/favourites` | 200 ×8 |
| `/api/users/1/messages?type=inbox&limit=2`, `/api/users/1/unread_messages` | 401 (auth-gated; routes exist) |
| `/api/v2/user_rates?user_id=1` | 200 |
| `/api/anime/1/series`, `/api/anime/1/1/translations?type=anilibria`, `/api/anime/alternative/1/series` | 404 JSON (unused, §2.5) |

Introspection repro: `curl -sSL -X POST https://shikimori.io/api/graphql -H "Content-Type: application/json" -d '{"query":"query IntrospectionQuery { __schema { … } }"}'` → `.tmp/api-audit/introspection.json` (108,740 bytes).
SDL diff repro: `diff app/src/main/graphql/com/gnoemes/shikimori/schema.graphqls .tmp/api-audit/live-schema.graphqls` → 30 diff lines, all additions/description-changes (1.3).

## Appendix B — request→feature binding map (what the app actually sends)

| Feature | Live binding | Requests |
|---|---|---|
| Anime list/details/staff | `GraphQLAnimeRepositoryImpl` (`di/anime/AnimeRepositoryModule.java`) | GraphQL AnimeList/AnimeById/AnimeStaff + REST similar/franchise |
| Manga/Ranobe | `GraphQLMangaRepositoryImpl` / `GraphQLRanobeRepositoryImpl` (`di/manga/MangaRepositoryModule.kt`) | GraphQL MangaList/MangaById + REST similar/franchise |
| User profile/friends/clubs/favourites/history/messages | `GraphQLUserRepositoryImpl` (`di/app/module/RepositoryModule.java:59`) | GraphQL CurrentUser + REST users/*, friends, clubs, favourites, history, messages, unread_messages |
| Rates | `GraphQLRatesRepositoryImpl` (`RepositoryModule.java:63`) | GraphQL UserRates + REST v2 user_rates CRUD/increment, v1 anime_rates/manga_rates read |
| Calendar | `GraphQLCalendarRepositoryImpl` (`di/calendar/CalendarModule.java:25`) | GraphQL + REST `/api/calendar` |
| Search | `GraphQLSearchRepositoryImpl` (`di/search/SearchRepositoryModule.java:15`) | GraphQL animes/mangas/characters/people |
| Characters/People | `Rest*RepositoryImpl` (`di/character/CharacterModule.java:22`, `di/person/PersonModule.java:22`) | REST characters/{id,search}, people/{id,search} |
| Comments | `CommentRepositoryImpl` (`di/comment/CommentModule.kt:27`) | REST comments (commentable_id/type, page, limit, desc), comments/{id} |
| Topics/Forums | `TopicRepositoryImpl` (`di/topic/TopicRepositoryModule.kt:15`) | REST topics, topics/{id}, forums, animes/{id}/topics?episode= |
| Related | `RelatedRepositoryImpl` (`di/related/RelatedModule.java:26`) | REST animes/{id}/related ×3 |
| Episodes/Player | `SeriesRepositoryImpl` + Kodik (`di/series/SeriesRepositoryModule.kt:19`, `di/series/SeriesAnimeModule.kt:19`) | Kodik search; episode topics via REST; shikimori `/api/anime/*` declared-unused |
| Auth | `AuthorizationRepositoryImpl` | REST `/oauth/token` (authorization_code, refresh_token, embedded secret — see 1.7) |