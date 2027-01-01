import { Component, inject } from '@angular/core';
import { MatButtonModule } from '@angular/material/button';
import { MatCardModule } from '@angular/material/card';
import { TranslocoDirective } from '@jsverse/transloco';
import { AuthService } from '../../core/auth/auth.service';
import { LanguageService } from '../../core/i18n/language.service';
import { EmailToggle } from '../profile/email-toggle';

// Pantalla de ajustes: idioma para todos y avisos por correo solo con sesión
@Component({
  selector: 'app-settings-page',
  imports: [EmailToggle, MatButtonModule, MatCardModule, TranslocoDirective],
  template: `
    <ng-container *transloco="let t">
      <h1 class="app-sr-only">{{ t('settings.title') }}</h1>

      <mat-card>
        <mat-card-content>
          <div class="row" role="group" [attr.aria-label]="t('settings.language')">
            <span>{{ t('settings.language') }}</span>
            <div class="options">
              @for (option of languages; track option.code) {
                @if (language.current() === option.code) {
                  <button mat-flat-button type="button" aria-pressed="true">{{ option.name }}</button>
                } @else {
                  <button mat-button type="button" aria-pressed="false" (click)="language.use(option.code)">
                    {{ option.name }}
                  </button>
                }
              }
            </div>
          </div>
          @if (auth.isAuthenticated()) {
            <app-email-toggle />
          }
        </mat-card-content>
      </mat-card>
    </ng-container>
  `,
  styles: `
    mat-card {
      max-width: 520px;
      margin: 0 auto;
    }

    .row {
      display: flex;
      flex-wrap: wrap;
      align-items: center;
      justify-content: space-between;
      gap: 8px;
      padding-top: 16px;
    }

    .options {
      display: flex;
      gap: 8px;
    }

    app-email-toggle {
      display: block;
      padding-top: 24px;
    }
  `,
})
export class SettingsPage {
  protected readonly auth = inject(AuthService);
  protected readonly language = inject(LanguageService);

  // Cada idioma se muestra con su propio nombre, sin traducir
  protected readonly languages = [
    { code: 'es', name: 'Español' },
    { code: 'en', name: 'English' },
  ] as const;
}
