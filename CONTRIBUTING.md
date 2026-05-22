# Contributing Guide

This document defines the end-to-end workflow every contributor (human or AI) must follow when working on this project. No implicit steps, no blind commands, and clear warnings where there is risk. If a command or rule is not understood, check the annexes at the bottom or ask for help before continuing.

---

## Project conventions

| Convention | Value |
|---|---|
| Integration branch | `develop` |
| Task tracker | Jira |
| Branch format | `feat/PKM-{number}-short-description` |
| FE test command | `ng test` |
| FE lint command | `ng lint` |
| FE dev server | `ng serve` |
| BE test command | `mvn test` |
| BE build command | `mvn package` |
| BE dev server | `mvn spring-boot:run` |
| Merge method | Squash merge |
| Required reviews | 1 approval (Tech Lead) |

---

## Roles

| Role | Responsibilities |
|------|-----------------|
| **Developer** | Implements features, writes tests, opens PRs |
| **Tech Lead (TL)** | Reviews code, performs QA, approves and merges PRs |

Only a Tech Lead can approve and merge PRs into `develop`. No one merges their own PR.

---

## Daily cycle diagram

```mermaid
flowchart TD
    A([Start of day]) --> B[git fetch --all --prune\ngit status]
    B --> C[git branch --show-current]
    C --> D{On develop?}
    D -- Yes --> E[git pull --ff-only origin develop]
    D -- No, on feature/fix branch --> F[git rebase origin/develop]
    D -- Unknown --> G[Ask for help\nbefore continuing]
    E --> H[Check Jira board]
    F --> H
    G --> H
    H --> I{Active task?}
    I -- Yes --> J[Resume existing branch\ngit checkout feat/PKM-...]
    I -- No --> K[Pick next prioritized task]
    K --> L[Move ticket to In Progress]
    L --> M[Create branch from develop]
    J --> N[Work cycle]
    M --> N
    N --> O[Write code + tests]
    O --> P[git add -p\ngit commit -m type: message]
    P --> Q{Task done?}
    Q -- No --> R{1-2 days passed?}
    R -- Yes --> S[git fetch origin\ngit rebase origin/develop]
    R -- No --> O
    S --> O
    Q -- Yes --> T[Pre-PR checklist]
    T --> U{Checklist OK?}
    U -- No --> O
    U -- Yes --> V[Open PR]
    V --> W[Respond to review]
    W --> X{Approved?}
    X -- No --> O
    X -- Yes --> Y[TL merges — delete branch]
    Y --> Z[Move ticket to Done]
    Z --> AA{More tasks today?}
    AA -- Yes --> K
    AA -- No --> AB[End of day checklist]
    AB --> AC([End of day])
```

---

## 1. Start of day

First thing before touching any code file.

### Sync remote info

```bash
git fetch --all --prune
git status
git branch --show-current
```

| Situation | Command | What it does |
|---|---|---|
| Check for remote changes | `git fetch --all --prune` | Updates local map of remote branches. Does not touch your files. |
| On `develop` | `git pull --ff-only origin develop` | Updates the integration branch only if it can fast-forward cleanly. |
| On a feature branch | `git rebase origin/develop` | Replays your commits on top of the latest remote develop. |
| Unknown branch | `git branch --show-current` | Shows current branch. |

**Do not use `git pull origin develop` inside a feature branch.** It can mix the integration branch into your feature with an unnecessary merge commit.

### Check Jira board

Verify:

- Tickets assigned to your user.
- New comments on tickets or PRs.
- Open PRs that need a response.
- New blockers or dependencies.
- Priorities updated by the team.

---

## 2. Pick a task

### Criteria for choosing a task

1. First: tasks assigned to your current sprint.
2. Second: unblocked tasks.
3. Third: highest priority tasks.
4. Never: take work outside scope without notifying the team.

### Before starting

1. Read the full ticket description.
2. Confirm acceptance criteria.
3. Check technical or functional dependencies.
4. Move the ticket to `In Progress`.
5. Assign the ticket to yourself if needed.

If the ticket does not explain what needs to be done, do not start coding. Ask for clarification first.

---

## 3. Create the branch and work

### Create the branch from `develop`

```bash
git checkout develop
git pull --ff-only origin develop
git checkout -b feat/PKM-123-short-description
```

**Branch naming rules:**

| Type | Prefix | Example |
|------|--------|---------|
| New feature | `feat/` | `feat/PKM-42-pokemon-detail` |
| Bug fix | `fix/` | `fix/PKM-58-card-loading` |
| Refactor | `refactor/` | `refactor/PKM-61-deck-service` |
| Documentation | `docs/` | `docs/PKM-70-api-readme` |
| Chore / config | `chore/` | `chore/PKM-75-update-deps` |

Rules:
- Always branch from `develop`, never from another feature branch.
- Use lowercase and hyphens only.
- Keep it short — the ticket number provides enough context.
- Everything must be in **English**.

### Work cycle

While developing:

1. Make a small change.
2. Run relevant tests.
3. Review the diff.
4. Create a commit.
5. Repeat.

```bash
git diff
git add -p
git commit -m "type(scope): description in imperative"
```

Valid examples:

```bash
git commit -m "feat(PKM-42): add pokemon detail page"
git commit -m "fix(PKM-58): resolve card loading on slow connections"
git commit -m "test(PKM-42): cover empty pokemon list case"
```

Minimum rules:
- One commit = one logical change.
- Do not use generic messages like `wip`, `fix`, `stuff`, `various changes`.
- If the change does not compile, avoid committing it unless it is a team-agreed WIP.

See detail in [Annex: commit guide](#annex-commit-guide).

### Keep the branch up to date

Every 1–2 days, or before opening a PR:

```bash
git fetch origin
git rebase origin/develop
```

Before rebasing:

```bash
git status
```

The branch must be clean. If there is work in progress:

```bash
git stash push -m "work in progress"
# or create a small commit if the change already makes sense
```

If there are conflicts during rebase:

```bash
# 1. Resolve conflict files
git add <resolved-file>
git rebase --continue

# To cancel the rebase:
git rebase --abort
```

If the branch was already pushed to remote, after rebase you may need:

```bash
git push --force-with-lease origin feat/PKM-123-short-description
```

Use `--force-with-lease` only on your own feature branch. Never use `git push --force`.

---

## 4. Pre-PR checklist

Before opening a PR, complete this checklist:

| # | Check | How to verify |
|---|---|---|
| 1 | Branch is updated against `develop` | `git fetch origin` + `git rebase origin/develop` |
| 2 | Relevant tests pass | Run the project test command |
| 3 | Lint/format OK | Run the lint command |
| 4 | Build OK if applicable | Run the build command |
| 5 | Local environment starts without errors | Run the dev server |
| 6 | No debug logs | Review `git diff develop..HEAD` |
| 7 | No hardcoded secrets | Search for tokens, passwords, API keys |
| 8 | Diff reviewed by the author | Read `git diff develop..HEAD` |
| 9 | PR has small scope | Check `git diff develop..HEAD --stat` |
| 10 | Ticket is updated | Check Jira |

Self-review: read the full diff before opening the PR as if you were the reviewer. It is the cheapest way to catch your own mistakes.

---

## 5. Open the PR

### Title format

```text
type(scope): short description - PKM-{number}
```

Examples:

```text
feat(deck): add pokemon card selection - PKM-42
fix(battle): handle missing energy card - PKM-58
docs(readme): add local setup steps - PKM-70
```

### Description template

```markdown
## What changes
Brief description of the change.

## Ticket
Closes PKM-{number}

## Main changes
- Change 1
- Change 2
- Change 3

## Tests
- [ ] Unit tests
- [ ] Integration tests (if applicable)
- [ ] Lint / format
- [ ] Build

## Risks / notes
- Known risk or relevant clarification
```

### Reviewers

- Assign the PR to a Tech Lead.
- If the change affects an API contract, database schema, or shared behavior, notify affected team members.
- If the PR is urgent, explain why.

---

## 6. Review flow

**As author:**
- Respond to all comments before requesting a new review.
- If you apply a suggestion, mark it as resolved.
- If you do not apply a suggestion, explain why.
- Avoid force push during review unless necessary after a rebase — if it happens, notify the reviewer.

**As Tech Lead (reviewer):**
- Review behavior, maintainability, security, performance, and tests.
- Do not block for personal preferences if style is already covered by the linter.
- Use clear prefixes:
  - `nit:` minor detail, non-blocking.
  - `question:` clarification request.
  - `blocker:` must be fixed before merge.
- If the PR is too large, request a split before reviewing in depth.

---

## 7. After merge

After the PR is merged:

```bash
git checkout develop
git pull --ff-only origin develop
git branch -d feat/PKM-123-short-description
```

If the platform did not delete the remote branch automatically:

```bash
git push origin --delete feat/PKM-123-short-description
```

Confirm:
- The ticket is closed or moved to `Done`.
- The integration branch compiles and passes checks.
- No manual tasks remain pending.
- The board reflects the real state.

---

## 8. End of day

Before stopping:

| # | Action |
|---|---|
| 1 | All important work is committed or saved in stash |
| 2 | The feature branch was pushed to remote |
| 3 | The ticket reflects the real state |
| 4 | Blockers are documented |
| 5 | Open PRs have description and tests informed |

If there is work in progress:

```bash
# Option 1: WIP commit if the team allows it
git add -A
git commit -m "chore: wip"
git push origin feat/PKM-123-short-description

# Option 2: local stash
git stash push -m "description of pending work"
```

Prefer real commits over WIP when possible. A WIP must be temporary.

---

## 9. Common errors and how to avoid them

| Error | How to avoid it |
|---|---|
| Direct push to `develop` | Use feature branches and PRs. Branch protection is enabled. |
| Outdated branch with large conflicts | Rebase against `origin/develop` every 1–2 days. |
| Giant PR | Split by behavior or by ticket. |
| Mixing feature + refactor + format | Separate commits or PRs when changes are distinct. |
| Committing secrets | Use environment variables and review diff before pushing. |
| Leaving debug logs | Search for `console.log`, `print`, `System.out`, `debugger`. |
| Missing tests | Add a test for new rules and fixed bugs. |
| Resolving lockfiles manually | Regenerate them with the corresponding package manager. |
| Risky force push | Use `--force-with-lease` and only on your own branch. |

---

## Documentation index

All project documentation lives in the `Docs/` folder at the root. Read these before starting:

| Document | What it covers | Read when |
|---|---|---|
| [`Docs/ENVIRONMENT_SETUP.md`](Docs/ENVIRONMENT_SETUP.md) | How to run BE and FE locally | Before writing your first line |
| [`Docs/GLOSSARY.md`](Docs/GLOSSARY.md) | Pokémon TCG game concepts: active Pokémon, bench, prize cards, special conditions, attack resolution | Before touching any game code |
| [`Docs/API_CONTRACT.md`](Docs/API_CONTRACT.md) | REST endpoints, WebSocket topics, game state payload shape | Before building any FE ↔ BE integration |
| [`Docs/ERROR_HANDLING_CONTRACT.md`](Docs/ERROR_HANDLING_CONTRACT.md) | `PokemonTcgException` hierarchy, typed error codes, response format | Before handling errors in FE or throwing exceptions in BE |
| [`Docs/DEFINITION_OF_DONE.md`](Docs/DEFINITION_OF_DONE.md) | Checklist for every task type — when is a ticket truly done | Before moving a ticket to Done |
| [`Docs/CODE_REVIEW_RULES.md`](Docs/CODE_REVIEW_RULES.md) | Review comment labels: `[BLOCKING]`, `[SUGGESTION]`, `[QUESTION]`, `[NITPICK]` | Before reviewing or opening a PR |

Architecture documentation:

| Document | What it covers |
|---|---|
| [`BE/README.md`](BE/README.md) | BE tech stack, layered architecture, design patterns, folder structure |
| [`BE/AGENTS.md`](BE/AGENTS.md) | Layer rules, Game Engine structure, Lombok rules, testing patterns |
| [`FE/README.md`](FE/README.md) | FE tech stack, feature-driven architecture, component rules |
| [`FE/AGENTS.md`](FE/AGENTS.md) | Angular best practices, signals, standalone components |

Each folder inside `BE/` and `FE/` also has its own `README.md` explaining what goes there.

---

## Branch protection rules (GitHub settings)

`develop` and `main` must be configured with:

- Require pull request before merging
- Require at least 1 approval
- Dismiss stale reviews when new commits are pushed
- Do not allow bypassing the above settings

---

## Quick reference

```
develop (protected)
    └── feat/PKM-123-short-description
            ├── 1. Branch from develop
            ├── 2. Code following AGENTS.md
            ├── 3. Conventional commits in English
            ├── 4. Pre-PR checklist
            ├── 5. Push + open PR → develop
            ├── 6. TL: code review + QA on the branch
            └── 7. TL approves → squash merge → delete branch
```

---

## Annex: commit guide

### Mandatory format

```text
type(scope): description in imperative, max 72 chars

[optional body: explain the WHY, not the what]
```

### Valid types

| Type | When to use | Example |
|---|---|---|
| `feat` | New functionality visible to user or consumer | `feat(PKM-42): add pokemon detail page` |
| `fix` | Correction of incorrect behavior | `fix(PKM-58): return 404 for missing resource` |
| `test` | Add or fix tests | `test(PKM-42): cover expired session` |
| `refactor` | Internal change with no functional change | `refactor(PKM-61): extract pricing service` |
| `docs` | Documentation only | `docs(PKM-70): add setup steps` |
| `chore` | Maintenance, configs, dependencies | `chore(deps): update test libraries` |
| `perf` | Performance improvement | `perf(PKM-80): add query cache` |
| `style` | Format without logic change | `style(api): apply formatter` |
| `ci` | Pipeline or check changes | `ci: run tests on pull requests` |

### Rules for good messages

- Use imperative: `add`, `fix`, `remove`.
- Lowercase, no trailing period.
- Choose a real scope from the system.
- Be specific.
- Explain the why in the body if context is not obvious.
- Do not list files — the diff already shows that.
- Do not use emotional or temporary messages: `please work`, `oops`, `fix again`.

### Commit body example

Good:

```text
fix(PKM-58): reject reused refresh tokens

Refresh tokens were only checked by expiration date. This allowed an old
token to be reused after logout if it had not expired yet. The service now
marks tokens as revoked during logout and rejects them on refresh.
```

Bad:

```text
fix: fix refresh

Changed some files and tests.
```

### Atomic commits

A commit must represent one reversible idea.

1. If I revert this commit, do I revert only one idea?
2. Does the message allow understanding the change without opening the diff?
3. Does the commit compile?
4. Are the related tests included?

If several answers are "no", split the commit.

---

## Annex: Git quick reference

### Command risk levels

| Risk | Commands | Meaning |
|---|---|---|
| Green | `git status`, `git diff`, `git log`, `git branch --show-current`, `git fetch` | Read-only. Do not change your files. |
| Yellow | `git checkout`, `git pull --ff-only`, `git rebase`, `git stash pop`, `git branch -d` | Change branch or local files. Read Git output carefully. |
| Red | `git push`, `git push --force-with-lease`, `git push origin --delete` | Change the remote. Verify destination branch before running. |

### Frequent commands

| Command | When to use | What it does |
|---|---|---|
| `git status` | Before committing, rebasing, or asking for help | Shows current branch and local changes. |
| `git branch --show-current` | When you do not know where you are | Shows the current branch. |
| `git fetch origin` | Before rebasing or checking remote | Brings remote info without touching files. |
| `git fetch --all --prune` | At start of day | Updates remotes and cleans deleted references. |
| `git checkout develop` | To go to the integration branch | Switches the active branch. |
| `git pull --ff-only origin develop` | While on `develop` | Updates only if it can fast-forward cleanly. |
| `git checkout -b feat/PKM-...` | When starting a task | Creates a new branch and moves to it. |
| `git add -p` | Before committing | Allows choosing changes by parts. |
| `git commit -m "..."` | Save a logical change | Creates a local commit. |
| `git diff develop..HEAD` | Before the PR | Shows differences against the integration branch. |
| `git rebase origin/develop` | Update feature branch | Replays your commits on top of the remote integration branch. |
| `git rebase --continue` | After resolving conflicts | Continues a paused rebase. |
| `git rebase --abort` | If rebase went wrong | Cancels the rebase. |
| `git push origin feat/PKM-...` | Push your branch | Publishes your branch to remote. |
| `git push --force-with-lease origin feat/PKM-...` | After rebasing an already-pushed branch | Updates remote with protection against overwriting others' changes. |
| `git stash push -m "message"` | Save local work without a commit | Saves changes temporarily. |
| `git stash pop` | Recover stash | Applies the last stash. Removes it from the stack if no conflicts. |
| `git branch -d feat/PKM-...` | After merge | Deletes the already-integrated local branch. |
| `git push origin --delete feat/PKM-...` | Delete remote branch | Removes the branch from remote. Confirm before running. |

### Golden rules

1. Read the full Git output before running another command.
2. If `CONFLICT` appears: resolve files, run `git add <file>`, then `git rebase --continue`.
3. If you do not understand the state, run `git status` and ask for help with that output.
4. Never use `git push --force` — use `--force-with-lease` only when it applies.
5. Never delete remote branches without confirming the PR was already merged.

### Quick glossary

| Term | Explanation |
|---|---|
| Integration branch | Stable branch where approved changes are integrated (`develop`). |
| Feature branch | Temporary branch for one task (`feat/*`, `fix/*`, `chore/*`). |
| Remote | Shared repository, normally GitHub. |
| Local | Your copy on your machine. |
| Commit | Saved point in history. |
| Working tree | Current files on disk. |
| Staging | Changes prepared for the next commit. |
| Diff | Comparison between two states of the code. |
| PR | Request to integrate a branch through review. |
| Squash merge | Integrates a PR as a single final commit. |
| Rebase | Replays your commits on top of another branch. |
| Conflict | Git cannot decide between incompatible changes. |
| Fast-forward | Simple update where the branch only moves forward. |
| Force push | Overwrites remote history. Avoid except in controlled cases. |
| `--force-with-lease` | Force push with protection if someone else changed the remote. |
| Stash | Temporary save of uncommitted changes. |
