import { HttpClient, provideHttpClient, withInterceptors } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { TestBed } from '@angular/core/testing';
import { Router, provideRouter } from '@angular/router';
import { beforeEach, describe, expect, it, vi } from 'vitest';
import { authInterceptor } from './auth.interceptor';
import { AuthService } from './auth.service';

// Cubre el interceptor: cabecera con el token, renovación y un solo reintento ante un 401, y redirección al login
describe('authInterceptor', () => {
  const tokens = (n: number) => ({
    accessToken: `access-${n}`,
    refreshToken: `refresh-${n}`,
    tokenType: 'Bearer',
    expiresInSeconds: 900,
  });
  const unauthorized = { status: 401, statusText: 'Unauthorized' };

  beforeEach(() => localStorage.clear());

  function setup() {
    TestBed.configureTestingModule({
      providers: [provideHttpClient(withInterceptors([authInterceptor])), provideHttpClientTesting(), provideRouter([])],
    });
    const navigate = vi.spyOn(TestBed.inject(Router), 'navigateByUrl').mockResolvedValue(true);
    return {
      auth: TestBed.inject(AuthService),
      client: TestBed.inject(HttpClient),
      http: TestBed.inject(HttpTestingController),
      navigate,
    };
  }

  // Deja una sesión iniciada con el access token access-1 y el refresh token refresh-1
  function logIn(auth: AuthService, http: HttpTestingController) {
    auth.login('ana@example.com', 'secret-pass').subscribe();
    http.expectOne('/api/auth/login').flush(tokens(1));
    http.expectOne('/api/users/me').flush({ id: 1, email: 'ana@example.com' });
  }

  it('adds the bearer token to API requests', () => {
    const { auth, client, http } = setup();
    logIn(auth, http);
    client.get('/api/portfolios').subscribe();

    expect(http.expectOne('/api/portfolios').request.headers.get('Authorization')).toBe('Bearer access-1');
  });

  it('does not add a token to authentication endpoints', () => {
    const { auth, client, http } = setup();
    logIn(auth, http);
    client.post('/api/auth/login', {}).subscribe();

    expect(http.expectOne('/api/auth/login').request.headers.has('Authorization')).toBe(false);
  });

  it('does not add a token to requests outside the API', () => {
    const { auth, client, http } = setup();
    logIn(auth, http);
    client.get('/i18n/es.json').subscribe();

    expect(http.expectOne('/i18n/es.json').request.headers.has('Authorization')).toBe(false);
  });

  it('sends no header when there is no session', () => {
    const { client, http } = setup();
    client.get('/api/instruments').subscribe();

    expect(http.expectOne('/api/instruments').request.headers.has('Authorization')).toBe(false);
  });

  it('refreshes the session and repeats the request after a 401', () => {
    const { auth, client, http } = setup();
    logIn(auth, http);
    const results: unknown[] = [];
    client.get('/api/portfolios').subscribe((body) => results.push(body));

    http.expectOne('/api/portfolios').flush({ code: 'UNAUTHORIZED' }, unauthorized);
    http.expectOne('/api/auth/refresh').flush(tokens(2));
    const retry = http.expectOne('/api/portfolios');
    expect(retry.request.headers.get('Authorization')).toBe('Bearer access-2');
    retry.flush([{ id: 1 }]);

    expect(results).toEqual([[{ id: 1 }]]);
  });

  it('uses a single refresh for simultaneous 401 responses', () => {
    const { auth, client, http } = setup();
    logIn(auth, http);
    client.get('/api/portfolios').subscribe();
    client.get('/api/users/me').subscribe();

    http.expectOne('/api/portfolios').flush({ code: 'UNAUTHORIZED' }, unauthorized);
    http.expectOne('/api/users/me').flush({ code: 'UNAUTHORIZED' }, unauthorized);
    http.expectOne('/api/auth/refresh').flush(tokens(2));

    http.expectOne('/api/portfolios').flush([]);
    http.expectOne('/api/users/me').flush({});
    http.verify();
  });

  it('goes to the login when the refresh token is rejected', () => {
    const { auth, client, http, navigate } = setup();
    logIn(auth, http);
    let status: number | undefined;
    client.get('/api/portfolios').subscribe({ error: (error) => (status = error.status) });

    http.expectOne('/api/portfolios').flush({ code: 'UNAUTHORIZED' }, unauthorized);
    http.expectOne('/api/auth/refresh').flush({ code: 'INVALID_REFRESH_TOKEN' }, unauthorized);

    expect(navigate).toHaveBeenCalledWith('/login');
    expect(status).toBe(401);
    expect(auth.isAuthenticated()).toBe(false);
  });

  it('does not repeat the request more than once', () => {
    const { auth, client, http } = setup();
    logIn(auth, http);
    let status: number | undefined;
    client.get('/api/portfolios').subscribe({ error: (error) => (status = error.status) });

    http.expectOne('/api/portfolios').flush({ code: 'UNAUTHORIZED' }, unauthorized);
    http.expectOne('/api/auth/refresh').flush(tokens(2));
    http.expectOne('/api/portfolios').flush({ code: 'UNAUTHORIZED' }, unauthorized);

    expect(status).toBe(401);
    http.expectNone('/api/auth/refresh');
  });

  it('does not refresh for errors other than 401', () => {
    const { auth, client, http } = setup();
    logIn(auth, http);
    let status: number | undefined;
    client.get('/api/portfolios').subscribe({ error: (error) => (status = error.status) });

    http.expectOne('/api/portfolios').flush({ code: 'PORTFOLIO_NOT_FOUND' }, { status: 404, statusText: 'Not Found' });

    expect(status).toBe(404);
    http.expectNone('/api/auth/refresh');
  });

  it('does not refresh when there is no refresh token', () => {
    const { client, http } = setup();
    let status: number | undefined;
    client.get('/api/portfolios').subscribe({ error: (error) => (status = error.status) });

    http.expectOne('/api/portfolios').flush({ code: 'UNAUTHORIZED' }, unauthorized);

    expect(status).toBe(401);
    http.expectNone('/api/auth/refresh');
  });
});