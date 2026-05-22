# Code Review Rules

> Reviews exist to catch real problems — correctness, rule compliance, security.
> Not to enforce personal preferences or prove who knows more.

---

## Who reviews what

| PR type | Required approvals | Who should review |
|---------|-------------------|------------------|
| Any change | 1 minimum | Any teammate |
| Changes to `game/` package | 1 minimum | Prefer someone who has worked in `game/` |
| Changes to `api/` or `websocket/` | 1 minimum | Coordinate with the frontend reviewer |
| Database migration | 1 minimum | Anyone — double-check it's not editing an existing migration |

**The author never merges their own PR.** The reviewer who approves does the merge.

---

## Turnaround SLA

- Review requests must be responded to within **24 hours**
- If you can't review within 24 hours: say so in the PR, so the author can find someone else
- If a PR sits for 48 hours without a response: the author raises it in the team channel

---

## What to check

Work through these in order. Don't start with nitpicks — start with correctness.

### 1. Correctness first

- Does it do what the Jira ticket says? Read the acceptance criteria.
- If it touches game logic: does the behavior match the XY1 rulebook? Cross-reference `CLAUDE.md`.
- Does it handle the edge cases the ticket describes?

### 2. Security

- Is opponent hand data ever included in a response? It must not be — only `handSize`.
- Are any deck or prize card contents exposed before the rules allow it?
- Are all validations in the backend? The frontend should not be the last line of defense.
- Any SQL built by string concatenation? Use parameterized queries only.

### 3. Tests

- Are there tests for the new behavior?
- Are XY1 edge cases covered? (First turn restrictions, confusion coin flip, simultaneous KO, etc.)
- Do the tests actually test behavior, or do they just call the method and assert it doesn't throw?
- Are coverage thresholds still met after the change?

### 4. Design patterns

- Is the game engine (`game/` package) free of Spring annotations?
- Is the attack pipeline using Chain of Responsibility correctly?
- Is new behavior using the right pattern from the mandatory list in `CODE_STANDARDS.md`?
- Is there business logic inside a controller? Move it to a service.

### 5. Naming and structure

- Do classes, methods, and variables follow `CODE_STANDARDS.md`?
- Are packages correct? (Domain model in `domain/model/`, not scattered)
- Test methods named `should_{expected}_{condition}`?

### 6. API (if applicable)

- Does the implementation match the agreed Swagger contract?
- Does the response shape follow the success/error envelope?
- Are error codes from the table in `ERROR_HANDLING_CONTRACT.md`?

---

## How to comment

Use these labels to communicate clearly:

| Label | Meaning |
|-------|---------|
| `[BLOCKING]` | Must be fixed before this PR can merge |
| `[SUGGESTION]` | Worth considering, but author decides |
| `[QUESTION]` | You don't understand something — ask before assuming it's wrong |
| `[NITPICK]` | Tiny style thing — author can fix or ignore, won't block merge |

Examples:

```
[BLOCKING] The opponent's full hand is included in the game state response at line 87.
This exposes private information to the client — remove the `hand` field and keep only `handSize`.

[SUGGESTION] The nested if at lines 43–60 could be extracted into a private method
`isValidEvolutionTarget()` — would make the intent clearer.

[QUESTION] Why is the energy validation happening after the confusion check (step 2)?
The rulebook says energy is checked at step 1. Is this intentional?

[NITPICK] Variable `p` at line 31 — could be `pokemon` for clarity.
```

---

## What NOT to do in a review

- Don't block a PR over personal style preferences not covered in `CODE_STANDARDS.md`
- Don't rewrite someone's logic in a comment — explain the problem and let them fix it
- Don't approve if you didn't actually read the code
- Don't leave a review without resolving every `[BLOCKING]` issue before approving

---

## Merging

1. All `[BLOCKING]` comments are resolved
2. At least 1 approval
3. All CI checks pass (build + tests)
4. No merge commits in the branch — if `develop` diverged, the author rebases first
5. Reviewer clicks **Squash and Merge** (keeps `develop` history clean)
6. Reviewer deletes the source branch after merge
7. Reviewer moves the Jira ticket to **Done** if the author hasn't already
