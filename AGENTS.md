# Shikimori App Remastered

Alternative Android client for Shikimori — an anime & manga community platform. Single-module Gradle app.

- Checks: `python3 tools/lint_comments.py` — comment count must stay ≤ the `.comment-ratchet` baseline; CI runs it on every push/PR.
- Secrets are committed in `gradle.properties` on purpose; CI overrides each only when the matching GitHub secret is set.
- Dead code to leave alone: `storio-*` dirs (excluded from `settings.gradle`) and `libs/` aars — drawer-behavior is used as source instead.
- No formatter/linter configured — match existing code.
- Pointers: issues → `docs/agents/issue-tracker.md` (fork `alernety/Shikimori-App-Remastered`; upstream read-only); labels → `docs/agents/triage-labels.md`; domain terms & decisions → `GLOSSARY.md` + `docs/adr/` → `docs/agents/domain.md`.