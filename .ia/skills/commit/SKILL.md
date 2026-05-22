---
name: commit
description: >
  Generates a conventional commit with a header and detailed body from staged/unstaged changes.
  Stages relevant files, writes the message, confirms with the user, then commits.
  Never pushes. Never adds AI attribution.
license: MIT
metadata:
  author: tpi-pokemon-2w2-18
  version: "1.0"
---

## When to use

- User runs `/commit`
- User says "hacé el commit", "commiteá", "generá el commit"

## Fixed rules

- NEVER push — stage + commit only
- NEVER add `Co-Authored-By` or any AI attribution
- NEVER use `git add .` or `git add -A` — always add specific file paths
- NEVER skip hooks (`--no-verify`)
- ALL commit message text must be in English
- If nothing is staged and nothing is modified, inform the user and stop

---

## Step 1 — Read the current state

Run in parallel:
- `git status` — see what is staged, unstaged, and untracked
- `git diff --cached` — full diff of staged changes
- `git diff` — full diff of unstaged changes
- `git log --oneline -5` — check recent commit style in this repo

---

## Step 2 — Decide what to stage

Analyze the changes and group them by concern:

- If staged + unstaged changes are part of the **same logical unit** → stage the unstaged ones too (by specific file path)
- If changes span **unrelated concerns** (e.g. a new feature AND a config fix) → tell the user, list the groups, and ask which files to include in this commit before continuing

Do not proceed past this step until staging is decided.

---

## Step 3 — Write the commit message

### Header

```
type(scope): short description in imperative, max 72 chars
```

**Type** — pick the one that best fits what changed:

| Type | When |
|------|------|
| `feat` | New functionality |
| `fix` | Bug fix |
| `docs` | Documentation only |
| `refactor` | Internal change, no behavior change |
| `test` | Tests added or fixed |
| `chore` | Config, dependencies, tooling, scaffolding |
| `style` | Formatting, no logic change |

**Scope** — use the affected area. Examples for this project:

`game` · `deck` · `player` · `lobby` · `engine` · `ws` · `be` · `fe` · `docs` · `setup` · `ci`

**Description rules:**
- Imperative: `add`, `fix`, `remove`, `update` — not `added`, `adds`, `fixed`
- Lowercase, no trailing period
- English only
- Specific — not "update files" or "fix stuff"

### Body

Blank line after the header, then a bullet list. Each bullet answers **what changed and why**:

```
- add LobbyPage placeholder with lazy route at /
- replace pokedex example with real feature routes in app.routes.ts
- add core/constants/api.ts as single source of truth for API base URL
```

Body rules:
- English only
- One bullet per logical change — not per file
- Omit file names unless they add clarity
- Explain intent, not what the diff already shows
- Body is mandatory when more than 1 file changed

---

## Step 4 — Show and confirm

Display the complete commit message in a code block:

```
type(scope): short description

- bullet 1
- bullet 2
- bullet 3
```

Then ask: **"Does this look right? (yes / adjust: ...)"**

**Stop and wait for the response. Do not commit yet.**

---

## Step 5 — Commit

Once the user confirms, run:

```bash
git commit -m "$(cat <<'EOF'
type(scope): short description

- bullet 1
- bullet 2
EOF
)"
```

Use a heredoc to preserve multi-line formatting.

After the commit, run `git log --oneline -3` and show the result so the user can confirm it landed correctly.

Remind the user: **push is their responsibility** (`git push origin <branch>`).
