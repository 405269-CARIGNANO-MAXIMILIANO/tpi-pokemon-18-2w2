Creá un ticket Jira para el proyecto CardClash (PTCG) en cintiacariddi.atlassian.net.

Descripción del ticket: $ARGUMENTS

**Pasos a seguir:**

1. Si $ARGUMENTS está vacío, corré `git diff HEAD --stat` y mirá el branch actual para inferir el contexto. Si aun así no hay suficiente info, preguntame qué hay que documentar.
2. Determiná si es **Backend** o **Frontend** según lo que afecte el cambio.
3. Generá el título con el formato exacto: `fix - [Backend|Frontend] - [nombre del endpoint o servicio]`
4. Creá el ticket con la tool `createJiraIssue`:
   - cloudId: `cintiacariddi.atlassian.net`
   - projectKey: `PTCG`
   - issueTypeName: `Tarea`
   - contentFormat: `markdown`
5. La descripción debe tener estas secciones en markdown:

```
## Resumen
Una línea de qué se va a hacer.

## Contexto
Por qué existe este problema / qué lo detectó.

## Cambios requeridos
Qué hay que cambiar. Incluí snippets de código si aplica (antes/después).

## Criterios de aceptación
* [ ] Criterio 1
* [ ] Criterio 2
```

6. Si el ticket depende de otro (ej: necesita una migración primero), mencionalo en los criterios con `Depende de: PTCG-XX`.
7. Después de crear el ticket, mostrá la URL resultante.
