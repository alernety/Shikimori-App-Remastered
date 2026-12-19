# Shikimori App Remastered — Agent Guide

- **Checks:** `python3 tools/lint_comments.py` — comment count must stay ≤ the `.comment-ratchet` baseline (CI runs it on every push/PR).
- **Secrets:** every key/token is committed in `gradle.properties` on purpose; CI overrides each only when the matching GitHub secret is set. They reach code as `BuildConfig` fields injected in `app/build.gradle`.
- **Dead code:** `storio-*` dirs are pre-Room leftovers, excluded from `settings.gradle` — leave alone. `libs/` aars are legacy; drawer-behavior is used as source (`com.infideap.drawerbehavior.AdvanceDrawerLayout`), its AAR line commented out in `app/build.gradle`.
- **Style:** no formatter/linter configured — match existing code.
- **Pointers:** issues live in the `alernety/Shikimori-App-Remastered` fork (gh pinned; upstream read-only) → `docs/agents/issue-tracker.md`; triage labels → `docs/agents/triage-labels.md`; domain language & decisions → `GLOSSARY.md` + `docs/adr/` → `docs/agents/domain.md`.