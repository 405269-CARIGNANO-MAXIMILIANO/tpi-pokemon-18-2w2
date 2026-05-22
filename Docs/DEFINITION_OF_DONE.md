# Definition of Done

> A task is **Done** when every single item below is checked.
> Partial completion is not done — it is in progress.

---

## For every task

- [ ] All acceptance criteria in the Jira ticket are met, one by one
- [ ] Code compiles with zero warnings
- [ ] No `TODO` or `FIXME` comments left in the diff
- [ ] At least one teammate has approved the PR
- [ ] Branch merged into `develop`
- [ ] Jira ticket moved to **Done**

---

## For backend tasks

- [ ] Unit tests written for every new public method
- [ ] All existing tests still pass (`mvn test`)
- [ ] JaCoCo coverage thresholds met:
  - Global: ≥ 80%
  - `RuleValidator`: ≥ 90%
  - `DamageCalculator`: ≥ 90%
  - `StatusEffectManager`: ≥ 90%
- [ ] No Spring annotations introduced inside the `game/` package
- [ ] Exceptions thrown use domain exception classes from `domain/exception/`
- [ ] Logger used instead of `System.out.println()`

---

## For frontend tasks

- [ ] TypeScript compiles in strict mode with zero errors (`ng build --configuration production`)
- [ ] No `any` types in the diff
- [ ] Component does not mutate game state locally
- [ ] Observable subscriptions are unsubscribed on component destroy

---

## For API tasks

- [ ] Swagger/OpenAPI reflects the new or updated endpoint
- [ ] Response shape follows the success/error envelope defined in `CODE_STANDARDS.md`
- [ ] HTTP status codes match the convention in `CODE_STANDARDS.md`
- [ ] Frontend team confirmed the contract before implementation

---

## For game engine tasks

- [ ] Behavior matches the XY1 rulebook (cross-reference `CLAUDE.md`)
- [ ] All XY1 edge cases for the changed rule are covered by tests
- [ ] Opponent's hand data is never exposed
- [ ] No direct call to `pokemontcg.io` inside game logic

---

## For database tasks

- [ ] Change is implemented as a new migration file (never edit existing migrations)
- [ ] Migration file follows naming: `V{n}__{description}.sql`
- [ ] Migration runs cleanly on a fresh database (`mvn flyway:migrate` or equivalent)
- [ ] Rollback strategy considered and documented if the migration is destructive
