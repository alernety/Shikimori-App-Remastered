# Shikimori App Remastered

Alternative Android client for Shikimori — an anime & manga community platform. Single-module Gradle app.

- Checks: `python3 tools/lint_comments.py` — comment count must stay ≤ the `.comment-ratchet` baseline.
- Secrets are committed in `gradle.properties` on purpose; CI overrides each only when the matching GitHub secret is set.
- No formatter/linter configured — match existing code.
- Coding standards (code, tests, PRs & reviews) → `CODING_STANDARDS.md`; `/code-review` reads it.
- Standalone repo: `gnoemes` remote is the original project, kept fetch-only as provenance (no push, no PRs).

## Agent skills

### Issue tracker

GitHub issues in the fork `alernety/Shikimori-App-Remastered`. See `docs/agents/issue-tracker.md`.

### Triage labels

The five canonical roles, at their defaults. See `docs/agents/triage-labels.md`.

### Domain docs

Single-context: `GLOSSARY.md` + `docs/adr/` at the root. See `docs/agents/domain.md`.