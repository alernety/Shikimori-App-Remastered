---
name: delete-comment
description: Sweep code comments — categorise each as Tautology, Excuse, Stale, or Decision Record; delete Tautology/Stale, delete Excuse and file an issue for the hack, move Decision Records into docs/adr/, then update the comment ratchet. Use when the user asks to remove, audit, or sweep comments, or types /delete-comment.
---

# Delete comments

The repo bans comments (ratchet: `.comment-ratchet`, enforced by
`.githooks/pre-commit` and CI). This skill repeats the 2026-12 sweep.

## Process

1. **Inventory**: `python tools/extract_comments.py` prints JSON of every
   comment block (string-safe; triple-quoted fixtures and vendored files
   handled). Review all of it — do not classify blind.

2. **Categorise** every block:
   - **Tautology** — repeats what the code already shows → delete.
   - **Stale** — references code that no longer exists → delete.
   - **Excuse** — justifies a hacky implementation → delete the comment
     AND file a GitHub issue to fix the implementation
     (`gh issue create --label ready-for-agent`, or `needs-triage` for
     open questions). The issue must name the file and the hack.
   - **Decision Record** — documents a non-obvious decision → delete
     from code and write the content into `docs/adr/NNNN-slug.md`
     (next free number; Context / Decision / Consequences).

3. **Never delete**: license/copyright headers, `@author` attributions,
   functional directives (`//noinspection`, `//region`, `//endregion`),
   and any comment inside a vendored file (listed in
   `tools/extract_comments.py:VENDORED` — TouchImageView, PlayerView,
   MaterialSpinner*, FastBlur, RuntimeTypeAdapterFactory,
   ViewStatePagerAdapter, CustomSpinner, `com/infideap/*`). Vendored
   comments keep upstream diffs clean.

4. **Apply** deletions with a script, never blind regex: mask strings
   first, delete whole comment lines, strip trailing comments, collapse
   leftover blank runs. One file at a time; keep a (file, line) → action
   map so keeps and ADR moves are explicit.

5. **Verify**: compile every affected source set —
   `gradlew.bat compileDebugKotlin compileDebugUnitTestKotlin
   compileDebugAndroidTestKotlin` on Windows (`./gradlew` on Unix; the
   committed `gradlew` is CRLF and fails under sh).

6. **Ratchet**: after the sweep, `python tools/lint_comments.py --init`
   lowers the baseline to the new count. The pre-commit hook and the CI
   "Comment ratchet" step fail any increase.

7. **Commit** per area with Conventional Commits
   (`chore(comments): ...`, `docs(adr): ...`). Files already over the
   20 KB pre-commit size gate need `--no-verify` with a note that the
   commit only shrinks them.

## Precedent

ADRs 0001–0007 in `docs/adr/` hold the decision records extracted by the
first sweep; issues #4–#13 hold the filed excuses.
