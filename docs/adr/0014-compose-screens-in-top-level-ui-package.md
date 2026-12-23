# Compose screens live in a top-level `ui/` package; old view dirs are deleted per feature

Migrated screens go into a new top-level `ui/` package — a self-contained subtree holding screens, ViewModels, shared components and the theme — rather than being rewritten in place inside the existing feature packages. Each feature migration deletes the old `presentation/view/<feature>/` and `presentation/presenter/<feature>/` alongside adding its `ui/` counterpart.

## Considered Options

- Migrate in place inside each existing feature package: rejected — would interleave Compose and View code inside every feature directory for the whole migration, with no point at which a feature is cleanly "done".

## Consequences

- Both trees coexist for the duration of the migration; a single-module Gradle build means no runtime cost.
- Each feature migration is a delete-plus-add, not an edit-in-place, so a reverted feature migration is a clean revert.