import { TestBed } from '@angular/core/testing';
import { ActivatedRouteSnapshot, Router, RouterStateSnapshot, UrlTree, provideRouter } from '@angular/router';
import { describe, expect, it } from 'vitest';
import { authGuard, guestGuard } from './auth.guard';
import { AuthService } from './auth.service';

// Cubre las guardas de rutas: privadas solo con sesión y login o registro solo sin ella
describe('route guards', () => {
  function run(guard: typeof authGuard, authenticated: boolean) {
    TestBed.configureTestingModule({
      providers: [provideRouter([]), { provide: AuthService, useValue: { isAuthenticated: () => authenticated } }],
    });
    const result = TestBed.runInInjectionContext(() => guard({} as ActivatedRouteSnapshot, {} as RouterStateSnapshot));
    return { result, router: TestBed.inject(Router) };
  }

  it('lets an authenticated user into private routes', () => {
    expect(run(authGuard, true).result).toBe(true);
  });

  it('sends an anonymous user from private routes to the login', () => {
    const { result, router } = run(authGuard, false);
    expect(router.serializeUrl(result as UrlTree)).toBe('/login');
  });

  it('lets an anonymous user into the login and register routes', () => {
    expect(run(guestGuard, false).result).toBe(true);
  });

  it('sends an authenticated user from the login and register routes to the portfolios', () => {
    const { result, router } = run(guestGuard, true);
    expect(router.serializeUrl(result as UrlTree)).toBe('/portfolios');
  });
});