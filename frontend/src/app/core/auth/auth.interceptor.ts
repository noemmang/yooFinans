import { HttpErrorResponse, HttpInterceptorFn } from '@angular/common/http';
import { inject } from '@angular/core';
import { Router } from '@angular/router';
import { catchError, switchMap, throwError } from 'rxjs';
import { AuthService } from './auth.service';

// Añade el access token a las peticiones a /api y, si la API responde 401, renueva la sesión una vez y repite la petición; si la sesión ya no existe, lleva al login
export const authInterceptor: HttpInterceptorFn = (request, next) => {
  const auth = inject(AuthService);
  const router = inject(Router);

  // Las rutas de autenticación llevan sus propias credenciales y lo que no es de la API no debe recibir el token
  if (!request.url.startsWith('/api/') || request.url.startsWith('/api/auth/')) {
    return next(request);
  }

  const withToken = (token: string) => request.clone({ setHeaders: { Authorization: `Bearer ${token}` } });
  const token = auth.accessToken();

  return next(token ? withToken(token) : request).pipe(
    catchError((error: unknown) => {
      if (!(error instanceof HttpErrorResponse) || error.status !== 401 || !auth.hasRefreshToken()) {
        return throwError(() => error);
      }
      // Renovación compartida entre peticiones simultáneas (ver AuthService.refresh) y un solo reintento
      return auth.refresh().pipe(
        catchError(() => {
          // Si la API rechazó la renovación, AuthService ya cerró la sesión: hay que volver a entrar; con un fallo de red se conserva
          if (!auth.isAuthenticated()) {
            void router.navigateByUrl('/login');
          }
          return throwError(() => error);
        }),
        switchMap((newToken) => next(withToken(newToken))),
      );
    }),
  );
};