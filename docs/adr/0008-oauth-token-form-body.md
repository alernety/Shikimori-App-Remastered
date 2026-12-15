# 0008 — OAuth token endpoint requires form-encoded body

Status: accepted (2026-12-15)

## Context

Sign-in in the app always failed silently: the WebView intercepted the OAuth
code, `AuthApi.getAccessToken` POSTed `/oauth/token`, and the user stayed a
guest with no visible error.

Two defects combined:

1. `AuthApi` passed every OAuth parameter (`grant_type`, `client_id`,
   `client_secret`, `code`, `redirect_uri`, `refresh_token`) as URL query
   parameters (`@Query`). The server (doorkeeper 5.6.6) only reads them from
   the form body. Verified against shikimori.io on 2026-12-15: query params
   return `400 {"error":"invalid_request","error_description":"Missing
   required parameter: grant_type."}`; the same params in a form body are
   accepted (a dummy code then yields the expected `invalid_grant`).
2. `AuthActivity` never overrode `showSystemMessage`, and the `BaseView`
   default is a no-op, so the 400 was swallowed — the WebView hid itself and
   the progress bar spun forever.

## Decision

- `AuthApi.getAccessToken` uses `@FormUrlEncoded` + `@Field` for all OAuth
  parameters. The refresh-token flow shares this method and inherits the fix.
- `AuthActivity` overrides `showSystemMessage` with a `Toast`, so sign-in
  failures are visible instead of silent.

## Consequences

Token exchange and token refresh now succeed end to end; a failed exchange
surfaces its HTTP error to the user. Any future endpoint that rejects
query-string parameters on POST will fail the same way as defect 1 — check
the body-vs-query convention before "fixing" `AuthApi` annotations.
