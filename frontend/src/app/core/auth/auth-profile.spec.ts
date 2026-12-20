import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { TestBed } from '@angular/core/testing';
import { describe, expect, it } from 'vitest';
import { AuthService } from './auth.service';

// Cubre el guardado del perfil: la petición PUT, la actualización del usuario en memoria y el error de la API
describe('AuthService.updateProfile', () => {
  const request = { username: 'Ana_99', avatar: 'data:image/jpeg;base64,/9j/AAAA' };

  function setup() {
    TestBed.configureTestingModule({ providers: [provideHttpClient(), provideHttpClientTesting()] });
    return { auth: TestBed.inject(AuthService), http: TestBed.inject(HttpTestingController) };
  }

  it('sends the profile with PUT /api/users/me/profile and keeps the returned user', () => {
    const { auth, http } = setup();
    const saved = { id: 1, email: 'ana@example.com', ...request };

    auth.updateProfile(request).subscribe();
    const req = http.expectOne('/api/users/me/profile');
    expect(req.request.method).toBe('PUT');
    expect(req.request.body).toEqual(request);
    req.flush(saved);

    expect(auth.user()).toEqual(saved);
    http.verify();
  });

  it('sends a null avatar to remove the photo', () => {
    const { auth, http } = setup();

    auth.updateProfile({ username: 'Ana_99', avatar: null }).subscribe();
    const req = http.expectOne('/api/users/me/profile');
    expect(req.request.body).toEqual({ username: 'Ana_99', avatar: null });
    req.flush({ id: 1, email: 'ana@example.com', username: 'Ana_99', avatar: null });

    expect(auth.user()?.avatar).toBeNull();
    http.verify();
  });

  it('keeps the previous user and passes the error on when the API rejects the profile', () => {
    const { auth, http } = setup();
    let failure: unknown = null;

    auth.updateProfile(request).subscribe({ error: (e: unknown) => (failure = e) });
    http.expectOne('/api/users/me/profile').flush({ code: 'USERNAME_ALREADY_USED' }, { status: 409, statusText: 'Conflict' });

    expect(failure).not.toBeNull();
    expect(auth.user()).toBeNull();
    http.verify();
  });
});
