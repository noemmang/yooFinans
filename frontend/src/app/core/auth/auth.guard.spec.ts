import { TestBed } from '@angular/core/testing';
import { ActivatedRouteSnapshot, Router, RouterStateSnapshot, UrlTree, provideRouter } from '@angular/router';
import { describe, expect, it } from 'vitest';
import { authGuard, guestGuard } from './auth.guard';
import { AuthService } from './auth.service';

// Cubre las guardas de rutas: privadas solo con sesión y login o registro solo sin ella
describe('route guards', () => {
  async function run(guard: typeof authGuard, authenticated: boolean, url = '/', ready = Promise.resolve()) {
    TestBed.configureTestingModule({
      providers: [
        provideRouter([]),
        { provide: AuthService, useValue: { isAuthenticated: () => authenticated, whenReady: () => ready } },
      ],
    });
    const state = { url } as RouterStateSnapshot;
    const result = await TestBed.runInInjectionContext(() => guard({} as ActivatedRouteSnapshot, state));
    return { result, router: TestBed.inject(Router) };
  }

  it('lets an authenticated user into private routes', async () => {
    expect((await run(authGuard, true)).result).toBe(true);
  });

  it('asks an anonymous user to log in and remembers the requested route', async () => {
    const { result, router } = await run(authGuard, false, '/simulation');
    expect(router.serializeUrl(result as UrlTree)).toBe('/login?returnUrl=%2Fsimulation');
  });

  it('waits for the session before deciding', async () => {
    let finish = () => {};
    let decided = false;
    const pending = run(authGuard, true, '/', new Promise<void>((resolve) => (finish = resolve))).then(() => (decided = true));
    await Promise.resolve();
    expect(decided).toBe(false);
    finish();
    await pending;
    expect(decided).toBe(true);
  });

  it('lets an anonymous user into the login and register routes', async () => {
    expect((await run(guestGuard, false)).result).toBe(true);
  });

  it('sends an authenticated user from the login and register routes to the portfolios', async () => {
    const { result, router } = await run(guestGuard, true);
    expect(router.serializeUrl(result as UrlTree)).toBe('/portfolios');
  });
});
