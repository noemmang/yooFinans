import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { TestBed } from '@angular/core/testing';
import { beforeEach, describe, expect, it } from 'vitest';
import { AuthService } from './auth.service';

// Cubre los tokens nuevos al cambiar la contraseña, la recuperación y el cierre de sesión al borrar la cuenta
describe('AuthService account', () => {
  let auth: AuthService;
  let http: HttpTestingController;

  beforeEach(() => {
    localStorage.clear();
    TestBed.configureTestingModule({ providers: [provideHttpClient(), provideHttpClientTesting()] });
    auth = TestBed.inject(AuthService);
    http = TestBed.inject(HttpTestingController);
  });

  it('asks for the recovery link and drops the session after resetting', () => {
    auth.changePassword('old-pass', 'new-password').subscribe();
    http.expectOne('/api/users/me/password').flush({ accessToken: 'a', refreshToken: 'r' });

    auth.requestPasswordReset('a@example.com', 'es').subscribe();
    const forgot = http.expectOne('/api/auth/password/forgot');
    expect(forgot.request.body).toEqual({ email: 'a@example.com', language: 'es' });
    forgot.flush(null);

    auth.resetPassword('token', 'another-pass').subscribe();
    http.expectOne('/api/auth/password/reset').flush(null);
    expect(auth.hasRefreshToken()).toBe(false);
  });

  it('keeps the new tokens after changing the password and clears them after deleting', () => {
    auth.changePassword('old-pass', 'new-password').subscribe();
    http.expectOne('/api/users/me/password').flush({ accessToken: 'a', refreshToken: 'r' });
    expect(auth.accessToken()).toBe('a');
    expect(auth.hasRefreshToken()).toBe(true);

    auth.deleteAccount('new-password').subscribe();
    http.expectOne('/api/users/me/delete').flush(null);
    expect(auth.hasRefreshToken()).toBe(false);
  });
});
