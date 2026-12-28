import { Component } from '@angular/core';
import { MatProgressSpinnerModule } from '@angular/material/progress-spinner';
import { TranslocoDirective } from '@jsverse/transloco';

// Indicador de carga de la zona de contenido, con su texto
@Component({
  selector: 'app-loading',
  imports: [MatProgressSpinnerModule, TranslocoDirective],
  template: `
    <div class="loading" role="status" *transloco="let t">
      <mat-spinner diameter="40" aria-hidden="true" />
      <p>{{ t('app.loading') }}</p>
    </div>
  `,
  styles: `
    .loading {
      display: flex;
      flex-direction: column;
      align-items: center;
      padding: 48px 16px;
      color: var(--mat-sys-on-surface-variant);
    }
  `,
})
export class Loading {}
