import { CurrencyPipe, DatePipe, DecimalPipe } from '@angular/common';
import { Component, computed, inject, input, signal } from '@angular/core';
import { rxResource } from '@angular/core/rxjs-interop';
import { MatButtonModule } from '@angular/material/button';
import { MatCardModule } from '@angular/material/card';
import { MatDialog } from '@angular/material/dialog';
import { TranslocoDirective } from '@jsverse/transloco';
import { errorCodeOf } from '../../core/api/api-error';
import { FundOrder, Instrument } from '../../core/api/api.models';
import { TradingApi } from '../../core/api/trading-api';
import { LanguageService } from '../../core/i18n/language.service';
import { confirmDelete } from '../../shared/confirm-dialog/confirm-dialog';
import { Icon } from '../../shared/icon/icon';

// Órdenes de fondos pendientes o rechazadas de una cartera; solo se muestra si hay alguna
@Component({
  selector: 'app-fund-orders',
  imports: [CurrencyPipe, DatePipe, DecimalPipe, Icon, MatButtonModule, MatCardModule, TranslocoDirective],
  templateUrl: './fund-orders.html',
  styleUrl: './investment-plans.scss',
})
export class FundOrders {
  private readonly api = inject(TradingApi);
  private readonly dialog = inject(MatDialog);
  protected readonly language = inject(LanguageService);

  readonly portfolioId = input.required<number>();
  readonly currency = input.required<string>();
  readonly instruments = input.required<Instrument[]>();
  // Cambia tras cada operación para volver a pedir las órdenes
  readonly version = input(0);

  protected readonly orders = rxResource({
    params: () => ({ id: this.portfolioId(), version: this.version() }),
    stream: ({ params }) => this.api.orders(params.id),
  });
  private readonly removeError = signal<string | null>(null);

  protected readonly errorCode = computed(() => {
    const error = this.orders.error();
    return error ? errorCodeOf(error) : this.removeError();
  });

  protected readonly byId = computed(() => new Map(this.instruments().map((i) => [i.id, i])));

  protected remove(order: FundOrder): void {
    const pending = order.status === 'PENDING';
    confirmDelete(this.dialog, {
      title: pending ? 'orders.cancelTitle' : 'orders.dismissTitle',
      message: pending ? 'orders.cancelMessage' : 'orders.dismissMessage',
      confirm: pending ? 'orders.cancel' : 'orders.dismiss',
      params: { name: this.byId().get(order.instrumentId)?.name ?? '' },
    }).subscribe(() => {
      this.removeError.set(null);
      this.api.removeOrder(this.portfolioId(), order.id).subscribe({
        next: () => this.orders.reload(),
        error: (error: unknown) => {
          this.removeError.set(errorCodeOf(error));
          this.orders.reload();
        },
      });
    });
  }
}
