Creá un Pull Request en GitHub para el branch actual del proyecto CardClash.

Contexto adicional: $ARGUMENTS

**Pasos a seguir:**

1. Corré en paralelo:
   - `git status`
   - `git log main..HEAD --oneline`
   - `git diff main...HEAD --stat`
2. Extraé el número de ticket Jira del nombre del branch (ej: `feature/ptcg-67` → `PTCG-67`). Si no hay número, pedímelo.
3. Buscá el ticket con `getJiraIssue` (cloudId: `cintiacariddi.atlassian.net`) para usar el summary como contexto del PR.
4. Si el branch no tiene upstream, corré `git push -u origin HEAD` primero.
5. Creá el PR con `gh pr create` usando este formato:

**Título:** `[PTCG-XX] descripción concisa del cambio`

**Body:**
```
## Qué hace este PR
- Bullet 1
- Bullet 2

## Jira
[PTCG-XX](https://cintiacariddi.atlassian.net/browse/PTCG-XX)

## Checklist
- [ ] Tests pasando
- [ ] Sin console.logs ni código de debug
- [ ] Criterios de aceptación del ticket cumplidos
- [ ] Sin cambios de formato no relacionados al ticket
```

6. Retorná la URL del PR creado.

**Convenciones del proyecto:**
- Branch base: `main`
- No force push, no --no-verify
- Conventional commits en el título (feat, fix, refactor, chore)
