# Coding standards

What `/code-review`'s Standards axis enforces, plus this repo's PR and review conventions.

## Code

- Security first: on a security-vs-convenience tradeoff, security wins.
- Code is self-explanatory and cleanly structured; no comments — `.comment-ratchet` blocks new ones (existing comments get swept via `/no-comments`).
- Early returns instead of nested conditionals.
- Fix root causes, never patch symptoms; weigh each change's impact on architecture and code quality, not just the immediate problem.
- Use logs for debugging.
- Never answer a question about this codebase without investigating it; comprehend the problem and validate the approach before implementing.

## Tests

- A testable feature must have tests.
- Order per task: implement → build green → user verifies visually → only then automated tests, so they encode confirmed behaviour. Where it makes sense, finish with instrumented tests on the emulator.

## Pull requests & reviews

- PR description: 3 lines maximum. UI changes: attach a screenshot or recording.
- Review the diff against the PR/issue's purpose. Findings unrelated to the change go in a separate section — never mixed into the review's main axes.
- Review recommendations are applied only after the user confirms.