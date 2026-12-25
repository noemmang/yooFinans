import { CurrencyPipe, DatePipe } from '@angular/common';
import { Component, TemplateRef, computed, inject, signal } from '@angular/core';
import { rxResource } from '@angular/core/rxjs-interop';
import { MatButtonModule } from '@angular/material/button';
import { MatCardModule } from '@angular/material/card';
import { MatDialog, MatDialogModule } from '@angular/material/dialog';
import { MatProgressBarModule } from '@angular/material/progress-bar';
import { TranslocoDirective } from '@jsverse/transloco';
import { AlertsApi } from '../../core/api/alerts-api';
import { errorCodeOf } from '../../core/api/api-error';
import { PriceAlert } from '../../core/api/api.models';
import { InstrumentsApi } from '../../core/api/instruments-api';
import { NotificationsApi } from '../../core/api/notifications-api';
import { LanguageService } from '../../core/i18n/language.service';
import { confirmDelete } from '../../shared/confirm-dialog/confirm-dialog';
import { AlertForm } from './alert-form';
import { Icon } from '../../shared/icon/icon';

// Pantalla de alertas: las que han saltado y las pendientes, alta en ventana emergente y borrado con confirmación
@Component({
  selector: 'app-alerts-page',
  imports: [Icon, 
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
  private readonly notifications = inject(NotificationsApi);
  private readonly dialog = inject(MatDialog);
  protected readonly language = inject(LanguageService);

  protected readonly instruments = rxResource({ stream: () => this.instrumentsApi.list() });
  protected readonly alerts = rxResource({ stream: () => this.api.list() });
  private readonly deleteError = signal<string | null>(null);

  protected readonly names = computed(
    () => new Map(this.instruments.hasValue() ? this.instruments.value().map((i) => [i.id, i.name]) : []),
  );

  protected readonly errorCode = computed(() => {
    const error = this.instruments.error() ?? this.alerts.error();
    return error ? errorCodeOf(error) : this.deleteError();
  });

  protected open(content: TemplateRef<unknown>): void {
    this.dialog.open(content, { width: '720px', maxWidth: '94vw', maxHeight: '96vh' });
  }

  // Una alerta nueva puede nacer ya cumplida
  protected refresh(): void {
    this.notifications.refreshUnread();
  }

  protected delete(alert: PriceAlert): void {
    confirmDelete(this.dialog, {
      title: 'alerts.deleteTitle',
      message: 'alerts.deleteMessage',
      confirm: 'alerts.confirm',
      params: { name: this.names().get(alert.instrumentId) ?? '' },
    }).subscribe(() => {
      this.deleteError.set(null);
      this.api.delete(alert.id).subscribe({
        next: () => this.alerts.reload(),
        error: (error: unknown) => this.deleteError.set(errorCodeOf(error)),
      });
    });
  }
}
