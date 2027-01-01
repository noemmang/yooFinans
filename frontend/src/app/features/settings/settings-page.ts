import { Component, inject } from '@angular/core';
import { MatButtonToggleModule } from '@angular/material/button-toggle';
import { MatCardModule } from '@angular/material/card';
import { TranslocoDirective } from '@jsverse/transloco';
import { AuthService } from '../../core/auth/auth.service';
import { LanguageService } from '../../core/i18n/language.service';
import { EmailToggle } from '../profile/email-toggle';

// Pantalla de ajustes: idioma para todos y avisos por correo solo con sesión
@Component({
  selector: 'app-settings-page',
  imports: [EmailToggle, MatButtonToggleModule, MatCardModule, TranslocoDirective],
  template: `
    <ng-container *transloco="let t">
      <h1 class="app-sr-only">{{ t('settings.title') }}</h1>

      <mat-card>
        <mat-card-content>
          <div class="row" role="group" [attr.aria-label]="t('settings.language')">
            <span>{{ t('settings.language') }}</span>
            <mat-button-toggle-group
              hideSingleSelectionIndicator
              [value]="language.current()"
              (change)="language.use($event.value)"
            >
              @for (option of languages; track option.code) {
                <mat-button-toggle [value]="option.code">{{ option.name }}</mat-button-toggle>
              }
            </mat-button-toggle-group>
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
