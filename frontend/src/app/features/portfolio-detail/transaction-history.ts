import { CurrencyPipe, DatePipe, DecimalPipe } from '@angular/common';
import { Component, computed, inject, input, linkedSignal, signal } from '@angular/core';
import { rxResource } from '@angular/core/rxjs-interop';
import { MatButtonModule } from '@angular/material/button';
import { MatDialogModule, MatDialogRef } from '@angular/material/dialog';
import { MatFormFieldModule } from '@angular/material/form-field';
import { MatProgressBarModule } from '@angular/material/progress-bar';
import { MatSelectModule } from '@angular/material/select';
import { TranslocoDirective } from '@jsverse/transloco';
import { errorCodeOf } from '../../core/api/api-error';
import { Instrument, Transaction } from '../../core/api/api.models';
import { TradingApi } from '../../core/api/trading-api';
import { LanguageService } from '../../core/i18n/language.service';

// Historial paginado de una cartera con filtros por tipo e instrumento; filtra y pagina el backend
@Component({
  selector: 'app-transaction-history',
  imports: [
    CurrencyPipe,
    DatePipe,
    DecimalPipe,
    MatButtonModule,
    MatDialogModule,
    MatFormFieldModule,
    MatProgressBarModule,
    MatSelectModule,
    TranslocoDirective,
  ],
  templateUrl: './transaction-history.html',
  styleUrl: './transaction-history.scss',
})
export class TransactionHistory {
  private readonly tradingApi = inject(TradingApi);
  // Solo existe dentro de una ventana emergente
  protected readonly dialogRef = inject(MatDialogRef, { optional: true });
  protected readonly language = inject(LanguageService);

  readonly portfolioId = input.required<number>();
  readonly instruments = input.required<Instrument[]>();
  // Cambia tras cada operación para volver a pedir el historial
  readonly version = input(0);

  // Vacío y 0 significan sin filtro
  protected readonly type = signal<Transaction['type'] | ''>('');
  protected readonly instrumentId = signal(0);
  // Vuelve a la primera página tras una operación
  protected readonly page = linkedSignal(() => {
    this.version();
    return 0;
  });

  protected readonly history = rxResource({
    params: () => ({
      portfolioId: this.portfolioId(),
      version: this.version(),
      page: this.page(),
      type: this.type() || undefined,
      instrumentId: this.instrumentId() || undefined,
    }),
    stream: ({ params }) => this.tradingApi.transactions(params.portfolioId, params),
  });

  protected readonly errorCode = computed(() => {
    const error = this.history.error();
    return error ? errorCodeOf(error) : null;
  });

  // Ticker de cada instrumento por id
  protected readonly tickers = computed(() => new Map(this.instruments().map((i) => [i.id, i.ticker])));

  // Cambiar un filtro vuelve a la primera página
  protected filterByType(type: Transaction['type'] | ''): void {
    this.type.set(type);
    this.page.set(0);
  }

  protected filterByInstrument(id: number): void {
    this.instrumentId.set(id);
    this.page.set(0);
  }
}
