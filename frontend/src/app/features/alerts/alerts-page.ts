import { CurrencyPipe, DatePipe } from '@angular/common';
import { Component, TemplateRef, computed, effect, inject, signal, untracked } from '@angular/core';
import { rxResource } from '@angular/core/rxjs-interop';
import { MatButtonModule } from '@angular/material/button';
import { MatCardModule } from '@angular/material/card';
import { MatDialog, MatDialogModule } from '@angular/material/dialog';
import { MatProgressBarModule } from '@angular/material/progress-bar';
import { TranslocoDirective } from '@jsverse/transloco';
import { AlertsApi } from '../../core/api/alerts-api';
import { errorCodeOf } from '../../core/api/api-error';
import { InstrumentsApi } from '../../core/api/instruments-api';
import { LanguageService } from '../../core/i18n/language.service';
import { AlertForm } from './alert-form';

// Pantalla de alertas: las que han saltado y las pendientes, alta en ventana emergente y borrado con confirmación
@Component({
  selector: 'app-alerts-page',
  imports: [
    AlertForm,
    CurrencyPipe,
    DatePipe,
    MatButtonModule,
    MatCardModule,
    MatDialogModule,
    MatProgressBarModule,
    TranslocoDirective,
  ],
  templateUrl: './alerts-page.html',
  styleUrl: './alerts-page.scss',
})
export class AlertsPage {
  private readonly api = inject(AlertsApi);
  private readonly instrumentsApi = inject(InstrumentsApi);
  private readonly dialog = inject(MatDialog);
  protected readonly language = inject(LanguageService);

  protected readonly instruments = rxResource({ stream: () => this.instrumentsApi.list() });
  protected readonly alerts = rxResource({ stream: () => this.api.list() });
  protected readonly confirming = signal<number | null>(null);
  private readonly deleteError = signal<string | null>(null);

  protected readonly tickers = computed(
    () => new Map(this.instruments.hasValue() ? this.instruments.value().map((i) => [i.id, i.ticker]) : []),
  );

  protected readonly errorCode = computed(() => {
    const error = this.instruments.error() ?? this.alerts.error();
    return error ? errorCodeOf(error) : this.deleteError();
  });

  constructor() {
    // Al mostrar avisos nuevos se marcan como vistos; la lista conserva la marca de "nuevo" hasta recargarse
    effect(() => {
      if (this.alerts.hasValue() && this.alerts.value().some((a) => a.triggeredDate && !a.seen)) {
        untracked(() => this.api.markSeen());
      }
    });
  }

  protected open(content: TemplateRef<unknown>): void {
    this.dialog.open(content, { width: '720px', maxWidth: '94vw', maxHeight: '96vh' });
  }

  // Una alerta nueva puede nacer ya cumplida
  protected refresh(): void {
    this.api.refreshUnseen();
  }

  protected delete(id: number): void {
    this.confirming.set(null);
    this.deleteError.set(null);
    this.api.delete(id).subscribe({
      next: () => {
        this.alerts.reload();
        this.api.refreshUnseen();
      },
      error: (error: unknown) => this.deleteError.set(errorCodeOf(error)),
    });
  }
}
