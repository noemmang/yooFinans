import { signal } from '@angular/core';
import { TestBed } from '@angular/core/testing';
import { TranslocoTestingModule } from '@jsverse/transloco';
import { vi } from 'vitest';
import { AuthService } from '../../core/auth/auth.service';
import { LanguageService } from '../../core/i18n/language.service';
import { SettingsPage } from './settings-page';

// Sin sesión se puede cambiar el idioma y no aparecen los avisos por correo
describe('SettingsPage', () => {
  it('changes the language and hides the email toggle without a session', () => {
    const use = vi.fn();
    TestBed.configureTestingModule({
      imports: [SettingsPage, TranslocoTestingModule.forRoot({ langs: { es: {} }, translocoConfig: { defaultLang: 'es' } })],
      providers: [
        { provide: AuthService, useValue: { isAuthenticated: signal(false) } },
        { provide: LanguageService, useValue: { current: signal('es'), use } },
      ],
    });
    const fixture = TestBed.createComponent(SettingsPage);
    fixture.detectChanges();

    fixture.nativeElement.querySelector('button[aria-pressed="false"]').click();

    expect(use).toHaveBeenCalledWith('en');
    expect(fixture.nativeElement.querySelector('app-email-toggle')).toBeNull();
  });
});
