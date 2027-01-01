import { signal } from '@angular/core';
import { TestBed } from '@angular/core/testing';
import { provideRouter } from '@angular/router';
import { TranslocoTestingModule } from '@jsverse/transloco';
import { AuthService } from '../../core/auth/auth.service';
import { UserMenu } from './user-menu';

// El botón de usuario muestra la foto si la hay y el icono genérico si no
describe('UserMenu', () => {
  it('shows the photo only when the user has one', () => {
    const user = signal({ email: 'ana@example.com', username: null, avatar: null as string | null });
    TestBed.configureTestingModule({
      imports: [UserMenu, TranslocoTestingModule.forRoot({ langs: { es: {} }, translocoConfig: { defaultLang: 'es' } })],
      providers: [provideRouter([]), { provide: AuthService, useValue: { user, isAuthenticated: signal(true) } }],
    });
    const fixture = TestBed.createComponent(UserMenu);
    fixture.detectChanges();
    expect(fixture.nativeElement.querySelector('img')).toBeNull();

    user.set({ ...user(), avatar: 'data:image/jpeg;base64,AA==' });
    fixture.detectChanges();
    expect(fixture.nativeElement.querySelector('img.photo')).not.toBeNull();
  });
});
