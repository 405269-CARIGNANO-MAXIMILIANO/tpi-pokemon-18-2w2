# Cambio — feature/auth-service

## BE

### `SecurityConfig.java`
- Se agregó configuración CORS que permite `http://localhost:4200` con todos los métodos HTTP y credenciales habilitadas.

---

## FE — Archivos nuevos

### `core/models/player.model.ts`
- Interfaces `Player` y `AuthResponse`.

### `core/services/auth.service.ts`
- Servicio con `login`, `register`, `checkUsername`, `logout` e `isAuthenticated`.
- Guarda el token en `localStorage` bajo la clave `cc_token`.

### `core/guards/auth.guard.ts`
- Guard funcional que redirige a `/login` si no hay token.

### `core/interceptors/auth.interceptor.ts`
- Interceptor que adjunta el `Bearer token` a cada request y redirige a `/login` ante un 401.

### `pages/login/login.page.ts` + `.html` + `.css`
- Página de login con campos usuario/email y contraseña, manejo de errores por código HTTP y navegación a `/register`.

---

## FE — Archivos modificados

### `app.config.ts`
- Se registró el `authInterceptor` en `provideHttpClient`.

### `app.routes.ts`
- Se agregó la ruta `/login` apuntando a `LoginPage`.
- Se añadió `canActivate: [authGuard]` a las rutas `/lobby`, `/player/:id`, `/decks`, `/decks/new`, `/decks/:id/edit`, `/game/:id` y `/pokedex`.

### `core/constants/api.ts`
- Se reemplazó `API_ENDPOINTS` por `API_ROUTES` con estructura anidada por dominio (`auth`, `players`, `cards`, etc.).
- Se mantiene `API_BASE_URL` y `WS_BASE_URL` para compatibilidad.

### `core/services/card.service.ts`
- Actualizado import de `API_ENDPOINTS` a `API_ROUTES`.

### `core/services/player.service.ts`
- Actualizado import de `API_ENDPOINTS` a `API_ROUTES`.

### `pages/landing/landing.page.ts`
- Reemplazado el chequeo directo de `localStorage` por `AuthService.isAuthenticated()`.

### `pages/registration/registration.page.html`
- Se implementó el formulario completo: usuario (con validación de disponibilidad en tiempo real), email y contraseña.

### `pages/registration/registration.page.ts`
- Lógica completa: debounce para verificar disponibilidad del username, validación de campos, llamada a `AuthService.register` y navegación al lobby.
