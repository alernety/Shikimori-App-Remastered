# Shikimori App Remastered

Alternative Android client for Shikimori — an anime & manga community platform. Single-module Gradle app.

- Checks: `python3 tools/lint_comments.py` — comment count must stay ≤ the `.comment-ratchet` baseline.
- Secrets are committed in `gradle.properties` on purpose; CI overrides each only when the matching GitHub secret is set.
- Dead code to leave alone: `storio-*` dirs and `libs/` aars — drawer-behavior is used as source instead.
- No formatter/linter configured — match existing code.
- Coding standards (code, tests, PRs & reviews) → `CODING_STANDARDS.md`; `/code-review` reads it.
- Pointers: issues → `docs/agents/issue-tracker.md`; labels → `docs/agents/triage-labels.md`; domain terms & decisions → `GLOSSARY.md` + `docs/adr/` (skill workflow: `docs/agents/domain.md`).
- Standalone repo: `gnoemes` remote is the original project, kept fetch-only as provenance (no push, no PRs).