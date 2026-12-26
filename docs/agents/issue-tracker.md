# Issue tracker: GitHub

Issues and specs for this repo live as GitHub issues in the fork `alernety/Shikimori-App-Remastered`. Use the `gh` CLI for all operations.

> **Fork caveat:** plain `gh` in this clone resolves to the upstream parent `gnoemes/Shikimori-App-Remastered`, which is read-only for this user. The clone's default is pinned with `gh repo set-default alernety/Shikimori-App-Remastered`; if a command ever targets `gnoemes/…`, pass `--repo alernety/Shikimori-App-Remastered` explicitly.

## Conventions

- **Create an issue**: `gh issue create --title "..." --body "..."`. Use a heredoc for multi-line bodies.
- **Read an issue**: `gh issue view <number> --json number,title,body,labels,comments`.
- **List issues**: `gh issue list --state open --json number,title,body,labels,comments --jq '[.[] | {number, title, body, labels: [.labels[].name], comments: [.comments[].body]}]'` with appropriate `--label` and `--state` filters.
- **Make an issue a sub-issue of a parent**: `gh issue create --parent <parent> ...`, or `gh issue edit <parent> --add-sub-issue <child>` afterwards (`gh` 2.94+). Older `gh`: `gh api --method POST repos/<owner>/<repo>/issues/<parent>/sub_issues -F sub_issue_id=<child-db-id>` (database id, as in **Blocking** below). Without sub-issues, put `Part of #<parent>` at the top of the child body.
- **Blocking**: GitHub's **native issue dependencies**, the canonical, UI-visible representation. Add an edge with `gh issue create --blocked-by <n>,<n> ...` or `gh issue edit <child> --add-blocked-by <blocker>` (`gh` 2.94+). Older `gh`: `gh api --method POST repos/<owner>/<repo>/issues/<child>/dependencies/blocked_by -F issue_id=<blocker-db-id>`, where `<blocker-db-id>` is the blocker's numeric **database id** (`gh api repos/<owner>/<repo>/issues/<n> --jq .id`, _not_ the `#number` or `node_id`). Where dependencies aren't available, fall back to a `Blocked by: #<n>, #<n>` line at the top of the child body. A ticket is unblocked when every blocker is closed.
- **Count open blockers**: `gh api repos/alernety/Shikimori-App-Remastered/issues/<n> --jq .issue_dependencies_summary.blocked_by` (open blockers only; 0 means startable). `gh issue view <n> --json blockedBy` also lists closed blockers, so filter it: `--jq '[.blockedBy.nodes[] | select(.state == "OPEN")] | length'`.
- **Comment on an issue**: `gh issue comment <number> --body "..."`
- **Apply / remove labels**: `gh issue edit <number> --add-label "..."` / `--remove-label "..."`
- **Close**: post the explanation with `gh issue comment <number> --body "..."`, then `gh issue close <number>`. On an already-closed issue, `gh issue close --comment` drops the comment and still exits 0.

File issues only into `alernety/Shikimori-App-Remastered`. Never file into the upstream `gnoemes/Shikimori-App-Remastered` (read-only) or `mattpocock/skills` (the repo these skills come from).

## Issue branches

Work each issue on its own branch. `master` is protected — no direct pushes; required check "Build Debug APK" (strict: branch must be up to date), review required — so the branch lands via PR. Standing rules:

- **Name**: issue branches start with the issue number, short and simple — `<n>-<slug>` (e.g. `61-hilt`); no "issue" word needed.
- **Commit footer**: every commit for the issue carries a footer with the issue number — `Closes #<n>` on the commit that completes it, `Refs #<n>` on partial ones.
- **Delete on merge**: merged branches are deleted immediately — remote via `--delete-branch`, local via `git branch -d/-D`, then `git fetch --prune` to clear stale refs.

When the issue's work is complete (committed, local checks green):

1. `git push -u origin <branch>`, then `gh pr create --base master --head <branch> --title "..." --body "..."`, with `Closes #<issue>` in the body so the merge closes the issue.
2. `gh pr merge <n> --rebase --delete-branch` — `--rebase` keeps history linear (no merge commit); `--delete-branch` removes the remote and local branch. Expected refusals: checks still running → merge with `--auto` (fires once they pass); branch out of date under strict mode → `git rebase master && git push --force-with-lease`, then merge again; required review (1 approval + `enforce_admins`) — on a solo fork the author cannot self-approve and `--admin` alone is refused, so temporarily PUT the full protection payload with `enforce_admins:false` (the `protection/enforce_admins` sub-endpoint returns 404; `required_status_checks` must use the flat `{strict, contexts}` shape), merge with `--admin`, then PUT it back to `true`.
3. The merge closes the issue via `Closes #<n>`; if the body lacked it, close per **Close** above.

## Pull requests as a triage surface

**PRs as a request surface: no.** _(Set to `yes` if this repo treats external PRs as feature requests; `/triage` reads this flag.)_

When set to `yes`, PRs run through the same labels and states as issues, using the `gh pr` equivalents:

- **Read a PR**: `gh pr view <number>`, then `gh pr view <number> --comments` (off a TTY, `--comments` prints only the comments, not the body), and `gh pr diff <number>` for the diff.
- **List external PRs for triage**: `gh api --paginate 'repos/{owner}/{repo}/pulls?state=open' --jq '.[] | select(.author_association | IN("OWNER","MEMBER","COLLABORATOR") | not) | {number, title, author: .user.login, author_association, labels: [.labels[].name]}'`.
- **Comment / label / close**: `gh pr comment`, `gh pr edit --add-label`/`--remove-label`, `gh pr close`.

GitHub shares one number space across issues and PRs, so a bare `#42` may be either: resolve with `gh pr view 42` and fall back to `gh issue view 42`.

## When a skill says "publish to the issue tracker"

Create a GitHub issue (in `alernety/Shikimori-App-Remastered`).

## When a skill says "fetch the relevant ticket"

Read it as in **Read an issue** above.

## Wayfinding operations

Used by `/wayfinder`. The **map** is a single issue with **child** issues as tickets.

- **Map**: a single issue labelled `wayfinder:map`, holding the Notes / Decisions-so-far / Fog body. `gh issue create --label wayfinder:map`.
- **Child ticket**: an issue linked to the map as a GitHub sub-issue (see **Make an issue a sub-issue of a parent**). Where sub-issues aren't enabled, add the child to a task list in the map body and put `Part of #<map>` at the top of the child body. Labels: `wayfinder:<type>` (`research`/`prototype`/`grilling`/`task`). Once claimed, the ticket is assigned to the driving dev.
- **Blocking**: see **Blocking** under Conventions.
- **Frontier query**: list the map's open children (`gh issue list --state open`, scoped to the map's sub-issues / task list), drop any with an open blocker (see **Count open blockers**, or an open issue in the `Blocked by` line) or an assignee; first in map order wins.
- **Claim**: `gh issue edit <n> --add-assignee @me`, the session's first write.
- **Resolve**: `gh issue comment <n> --body "<answer>"`, then `gh issue close <n>`, then append a context pointer (gist + link) to the map's Decisions-so-far.