import { HttpInterceptorFn } from '@angular/common/http';
import { inject } from '@angular/core';
import { Router } from '@angular/router';
import { catchError, throwError } from 'rxjs';
import { TOKEN_KEY } from '../services/auth.service';
import { LogService } from '../services/log.service';

export const authInterceptor: HttpInterceptorFn = (req, next) => {
  const router = inject(Router);
  const log    = inject(LogService);
  const token  = localStorage.getItem(TOKEN_KEY);

  const authReq = token
    ? req.clone({ setHeaders: { Authorization: `Bearer ${token}` } })
    : req;

  return next(authReq).pipe(
    catchError(error => {
      const url    = req.url;
      const status = error.status;

      if (status === 401 || status === 403) {
        log.warn('AuthInterceptor', `${status} en ${url} — sesión expirada, redirigiendo a login`);
        localStorage.removeItem(TOKEN_KEY);
        router.navigate(['/login']);
      } else if (status >= 500) {
        log.error('AuthInterceptor', `Error ${status} en ${url}`, error.error?.message ?? error.message);
      } else if (status >= 400) {
        log.warn('AuthInterceptor', `Error ${status} en ${url}`, error.error?.message ?? error.message);
      } else {
        log.error('AuthInterceptor', `Error de red en ${url}`, error.message);
      }

      return throwError(() => error);
    })
  );
};
