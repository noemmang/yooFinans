import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { TestBed } from '@angular/core/testing';
import { beforeEach, describe, expect, it } from 'vitest';
import { AuthService } from './auth.service';

// Cubre la sesión: login, registro, renovación compartida, cierre de sesión y recuperación al arrancar
describe('AuthService', () => {
  const tokens = (n: number) => ({
    accessToken: `access-${n}`,
    refreshToken: `refresh-${n}`,
    tokenType: 'Bearer',
    expiresInSeconds: 900,
  });
  const user = { id: 1, email: 'ana@example.com' };
  const REFRESH_KEY = 'yoofinans.refreshToken';

  beforeEach(() => localStorage.clear());

  function setup() {
    TestBed.configureTestingModule({ providers: [provideHttpClient(), provideHttpClientTesting()] });
    return { auth: TestBed.inject(AuthService), http: TestBed.inject(HttpTestingController) };
  }

  it('stores the tokens and loads the user on login', () => {
    const { auth, http } = setup();
    auth.login('ana@example.com', 'secret-pass').subscribe();
    const login = http.expectOne('/api/auth/login');
    expect(login.request.body).toEqual({ email: 'ana@example.com', password: 'secret-pass' });
    login.flush(tokens(1));
    http.expectOne('/api/users/me').flush(user);

    expect(auth.accessToken()).toBe('access-1');
    expect(auth.isAuthenticated()).toBe(true);
    expect(auth.user()).toEqual(user);
    expect(localStorage.getItem(REFRESH_KEY)).toBe('refresh-1');
  });

  it('keeps the session when loading the user fails', () => {
    const { auth, http } = setup();
    auth.login('ana@example.com', 'secret-pass').subscribe();
    http.expectOne('/api/auth/login').flush(tokens(1));
    http.expectOne('/api/users/me').flush(null, { status: 500, statusText: 'Server Error' });

    expect(auth.isAuthenticated()).toBe(true);
    expect(auth.user()).toBeNull();
  });

  it('registers and then logs in with the same credentials', () => {
    const { auth, http } = setup();
    auth.register('ana@example.com', 'secret-pass').subscribe();
    http.expectOne('/api/auth/register').flush(user, { status: 201, statusText: 'Created' });
    const login = http.expectOne('/api/auth/login');
    expect(login.request.body).toEqual({ email: 'ana@example.com', password: 'secret-pass' });
    login.flush(tokens(1));
    http.expectOne('/api/users/me').flush(user);

    expect(auth.isAuthenticated()).toBe(true);
  });

  it('does not log in when the credentials are rejected', () => {
    const { auth, http } = setup();
    let failed = false;
    auth.login('ana@example.com', 'wrong').subscribe({ error: () => (failed = true) });
    http.expectOne('/api/auth/login').flush({ code: 'INVALID_CREDENTIALS' }, { status: 401, statusText: 'Unauthorized' });

    expect(failed).toBe(true);
    expect(auth.isAuthenticated()).toBe(false);
    expect(localStorage.getItem(REFRESH_KEY)).toBeNull();
  });

  it('shares one request between simultaneous refreshes', () => {
    localStorage.setItem(REFRESH_KEY, 'refresh-0');
    const { auth, http } = setup();
    const results: string[] = [];
    auth.refresh().subscribe((token) => results.push(token));
    auth.refresh().subscribe((token) => results.push(token));

    const refresh = http.expectOne('/api/auth/refresh');
    expect(refresh.request.body).toEqual({ refreshToken: 'refresh-0' });
    refresh.flush(tokens(2));

    expect(results).toEqual(['access-2', 'access-2']);
    expect(localStorage.getItem(REFRESH_KEY)).toBe('refresh-2');
    http.verify();
  });

  it('can refresh again after a refresh has finished', () => {
    localStorage.setItem(REFRESH_KEY, 'refresh-0');
    const { auth, http } = setup();
    auth.refresh().subscribe();
    http.expectOne('/api/auth/refresh').flush(tokens(2));
    auth.refresh().subscribe();
    const second = http.expectOne('/api/auth/refresh');
    expect(second.request.body).toEqual({ refreshToken: 'refresh-2' });
    second.flush(tokens(3));
  });

  it('clears the session when the API rejects the refresh token', () => {
    localStorage.setItem(REFRESH_KEY, 'refresh-0');
    const { auth, http } = setup();
    auth.refresh().subscribe({ error: () => undefined });
    http.expectOne('/api/auth/refresh').flush({ code: 'INVALID_REFRESH_TOKEN' }, { status: 401, statusText: 'Unauthorized' });

    expect(localStorage.getItem(REFRESH_KEY)).toBeNull();
    expect(auth.isAuthenticated()).toBe(false);
  });

  it('keeps the refresh token when the refresh fails because of the network', () => {
    localStorage.setItem(REFRESH_KEY, 'refresh-0');
    const { auth, http } = setup();
    auth.refresh().subscribe({ error: () => undefined });
    http.expectOne('/api/auth/refresh').error(new ProgressEvent('error'));

    expect(localStorage.getItem(REFRESH_KEY)).toBe('refresh-0');
  });

  it('fails to refresh when there is no refresh token', () => {
    const { auth, http } = setup();
    let failed = false;
    auth.refresh().subscribe({ error: () => (failed = true) });

    expect(failed).toBe(true);
    http.expectNone('/api/auth/refresh');
  });

  it('revokes the refresh token and clears everything on logout', () => {
    const { auth, http } = setup();
    auth.login('ana@example.com', 'secret-pass').subscribe();
    http.expectOne('/api/auth/login').flush(tokens(1));
    http.expectOne('/api/users/me').flush(user);

    auth.logout();
    const logout = http.expectOne('/api/auth/logout');
    expect(logout.request.body).toEqual({ refreshToken: 'refresh-1' });
    logout.flush(null, { status: 204, statusText: 'No Content' });

    expect(auth.isAuthenticated()).toBe(false);
    expect(auth.user()).toBeNull();
    expect(localStorage.getItem(REFRESH_KEY)).toBeNull();
  });

  it('does nothing when restoring a session without a refresh token', async () => {
    const { auth, http } = setup();
    await auth.restoreSession();

    expect(auth.isAuthenticated()).toBe(false);
    http.expectNone('/api/auth/refresh');
  });

  it('restores the session with the stored refresh token', async () => {
    localStorage.setItem(REFRESH_KEY, 'refresh-0');
    const { auth, http } = setup();
    const restored = auth.restoreSession();
    expect(auth.restoring()).toBe(true);
    http.expectOne('/api/auth/refresh').flush(tokens(2));
    http.expectOne('/api/users/me').flush(user);
    await restored;
    expect(auth.restoring()).toBe(false);

    expect(auth.isAuthenticated()).toBe(true);
    expect(auth.user()).toEqual(user);
  });

  it('finishes without a session when the stored refresh token is rejected', async () => {
    localStorage.setItem(REFRESH_KEY, 'refresh-0');
    const { auth, http } = setup();
    const restored = auth.restoreSession();
    http.expectOne('/api/auth/refresh').flush({ code: 'INVALID_REFRESH_TOKEN' }, { status: 401, statusText: 'Unauthorized' });
    await restored;

    expect(auth.isAuthenticated()).toBe(false);
    expect(localStorage.getItem(REFRESH_KEY)).toBeNull();
  });
});