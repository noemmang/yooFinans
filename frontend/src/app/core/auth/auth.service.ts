import { HttpClient, HttpErrorResponse } from '@angular/common/http';
import { Injectable, computed, inject, signal } from '@angular/core';
import {
  Observable,
  catchError,
  finalize,
  firstValueFrom,
  map,
  of,
  shareReplay,
  switchMap,
  tap,
  throwError,
} from 'rxjs';
import { TokenResponse, UpdateProfileRequest, User } from '../api/api.models';

const REFRESH_TOKEN_KEY = 'yoofinans.refreshToken';

// Sesión del usuario: el access token vive solo en memoria y el refresh token en localStorage para sobrevivir a una recarga
@Injectable({ providedIn: 'root' })
export class AuthService {
  private readonly http = inject(HttpClient);
  private readonly accessTokenState = signal<string | null>(null);
  private readonly userState = signal<User | null>(null);

  // Renovación en curso: las llamadas simultáneas la comparten, porque dos renovaciones con el mismo token activarían la detección de reutilización
  private refreshInFlight: Observable<string> | null = null;

  // Recuperación de la sesión al arrancar: la app no la espera para pintarse, pero las guardas sí
  private readonly restoringState = signal(false);
  private restored: Promise<void> = Promise.resolve();

  readonly accessToken = this.accessTokenState.asReadonly();
  readonly user = this.userState.asReadonly();
  readonly restoring = this.restoringState.asReadonly();
  readonly isAuthenticated = computed(() => this.accessTokenState() !== null);

  // Entra con correo y contraseña: guarda los tokens y carga el usuario; falla con el código de la API si las credenciales no valen
  login(email: string, password: string): Observable<void> {
    return this.http.post<TokenResponse>('/api/auth/login', { email, password }).pipe(
      tap((tokens) => this.saveTokens(tokens)),
      switchMap(() => this.loadUser()),
    );
  }

  // Crea la cuenta y entra con ella
  register(email: string, password: string): Observable<void> {
    return this.http.post<User>('/api/auth/register', { email, password }).pipe(switchMap(() => this.login(email, password)));
  }

  // Cambia el refresh token por un par nuevo y devuelve el access token; si la API lo rechaza (4xx) cierra la sesión, y si es un fallo de red la conserva
  refresh(): Observable<string> {
    if (this.refreshInFlight) {
      return this.refreshInFlight;
    }
    const refreshToken = this.readRefreshToken();
    if (!refreshToken) {
      return throwError(() => new Error('NO_REFRESH_TOKEN'));
    }
    this.refreshInFlight = this.http.post<TokenResponse>('/api/auth/refresh', { refreshToken }).pipe(
      tap((tokens) => this.saveTokens(tokens)),
      map((tokens) => tokens.accessToken),
      catchError((error: unknown) => {
        if (error instanceof HttpErrorResponse && error.status >= 400 && error.status < 500) {
          this.clearSession();
        }
        return throwError(() => error);
      }),
      finalize(() => (this.refreshInFlight = null)),
      shareReplay({ bufferSize: 1, refCount: false }),
    );
    return this.refreshInFlight;
  }

  // Guarda nombre de usuario y foto con PUT /api/users/me/profile y actualiza el usuario en memoria; falla con el código de la API
  updateProfile(request: UpdateProfileRequest): Observable<void> {
    return this.http.put<User>('/api/users/me/profile', request).pipe(
      tap((user) => this.userState.set(user)),
      map(() => undefined),
    );
  }

  // Cambia la contraseña; la API cierra las demás sesiones y devuelve tokens nuevos para esta
  changePassword(currentPassword: string, newPassword: string): Observable<void> {
    return this.http.post<TokenResponse>('/api/users/me/password', { currentPassword, newPassword }).pipe(
      tap((tokens) => this.saveTokens(tokens)),
      map(() => undefined),
    );
  }

  // Pide el correo con el enlace de recuperación; la API responde igual exista o no la cuenta
  requestPasswordReset(email: string, language: string): Observable<void> {
    return this.http.post<void>('/api/auth/password/forgot', { email, language });
  }

  // Cambia la contraseña con el enlace; la API cierra todas las sesiones, así que se borra también la local
  resetPassword(token: string, newPassword: string): Observable<void> {
    return this.http.post<void>('/api/auth/password/reset', { token, newPassword }).pipe(tap(() => this.clearSession()));
  }

  // Borra la cuenta y, solo si la API lo confirma, la sesión local
  deleteAccount(password: string): Observable<void> {
    return this.http.post<void>('/api/users/me/delete', { password }).pipe(tap(() => this.clearSession()));
  }

  // Indica si hay un refresh token guardado (el interceptor solo intenta renovar si lo hay)
  hasRefreshToken(): boolean {
    return this.readRefreshToken() !== null;
  }

  // Al arrancar la app: si quedó un refresh token, intenta recuperar la sesión; nunca falla, como mucho deja al usuario sin sesión
  restoreSession(): Promise<void> {
    if (!this.hasRefreshToken()) {
      return this.restored;
    }
    this.restoringState.set(true);
    this.restored = firstValueFrom(
      this.refresh().pipe(
        switchMap(() => this.loadUser()),
        catchError(() => of(undefined)),
      ),
    ).finally(() => this.restoringState.set(false));
    return this.restored;
  }

  // Se cumple cuando ya se sabe si hay sesión o no
  whenReady(): Promise<void> {
    return this.restored;
  }

  // Cierra la sesión: avisa a la API para revocar el refresh token (sin esperar su respuesta) y borra todo en local
  logout(): void {
    const refreshToken = this.readRefreshToken();
    if (refreshToken) {
      this.http.post('/api/auth/logout', { refreshToken }).subscribe({ error: () => undefined });
    }
    this.clearSession();
  }

  // Borra tokens y usuario de la memoria y del almacenamiento
  clearSession(): void {
    this.accessTokenState.set(null);
    this.userState.set(null);
    this.writeRefreshToken(null);
  }

  // Guarda el par de tokens recibido: access en memoria y refresh en el almacenamiento
  private saveTokens(tokens: TokenResponse): void {
    this.accessTokenState.set(tokens.accessToken);
    this.writeRefreshToken(tokens.refreshToken);
  }

  // Carga el usuario con GET /api/users/me; sus datos son solo para mostrarlos, así que un fallo no invalida la sesión
  private loadUser(): Observable<void> {
    return this.http.get<User>('/api/users/me').pipe(
      tap((user) => this.userState.set(user)),
      map(() => undefined),
      catchError(() => of(undefined)),
    );
  }

  private readRefreshToken(): string | null {
    try {
      return localStorage.getItem(REFRESH_TOKEN_KEY);
    } catch {
      // Sin almacenamiento (por ejemplo, modo privado): la sesión dura solo hasta recargar
      return null;
    }
  }

  private writeRefreshToken(token: string | null): void {
    try {
      if (token === null) {
        localStorage.removeItem(REFRESH_TOKEN_KEY);
      } else {
        localStorage.setItem(REFRESH_TOKEN_KEY, token);
      }
    } catch {
      // Sin almacenamiento: se ignora, el access token en memoria sigue valiendo
    }
  }
}