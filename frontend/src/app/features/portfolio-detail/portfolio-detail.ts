import { CurrencyPipe, DatePipe, DecimalPipe } from '@angular/common';
import { Component, computed, inject } from '@angular/core';
import { rxResource } from '@angular/core/rxjs-interop';
import { MatCardModule } from '@angular/material/card';
import { MatProgressBarModule } from '@angular/material/progress-bar';
import { ActivatedRoute, RouterLink } from '@angular/router';
import { TranslocoDirective } from '@jsverse/transloco';
import { errorCodeOf } from '../../core/api/api-error';
import { InstrumentsApi } from '../../core/api/instruments-api';
import { PortfoliosApi } from '../../core/api/portfolios-api';
import { TradingApi } from '../../core/api/trading-api';
import { LanguageService } from '../../core/i18n/language.service';
import { FeesForm } from './fees-form';
import { TradeForm } from './trade-form';

// Pantalla de una cartera: saldo, compra y venta, posiciones, historial y comisiones
@Component({
  selector: 'app-portfolio-detail',
  imports: [
    CurrencyPipe,
    DatePipe,
    DecimalPipe,
    FeesForm,
    MatCardModule,
    MatProgressBarModule,
    RouterLink,
    TradeForm,
    TranslocoDirective,
  ],
  templateUrl: './portfolio-detail.html',
  styleUrl: './portfolio-detail.scss',
})
export class PortfolioDetail {
  private readonly portfoliosApi = inject(PortfoliosApi);
  private readonly tradingApi = inject(TradingApi);
  private readonly instrumentsApi = inject(InstrumentsApi);
  protected readonly language = inject(LanguageService);
  protected readonly id = Number(inject(ActivatedRoute).snapshot.paramMap.get('id'));

  protected readonly portfolio = rxResource({ stream: () => this.portfoliosApi.get(this.id) });
  protected readonly instruments = rxResource({ stream: () => this.instrumentsApi.list() });
  protected readonly holdings = rxResource({ stream: () => this.tradingApi.holdings(this.id) });
  protected readonly transactions = rxResource({ stream: () => this.tradingApi.transactions(this.id) });

  // Primer error de carga, como código de la API
  protected readonly errorCode = computed(() => {
    const error =
      this.portfolio.error() ?? this.instruments.error() ?? this.holdings.error() ?? this.transactions.error();
    return error ? errorCodeOf(error) : null;
  });

  // Ticker de cada instrumento por id, para posiciones e historial
  protected readonly tickers = computed(
    () => new Map((this.instruments.hasValue() ? this.instruments.value() : []).map((i) => [i.id, i.ticker])),
  );

  // Tras una operación vuelve a pedir al backend saldo, posiciones e historial (aquí no se calcula nada)
  protected reload(): void {
    this.portfolio.reload();
    this.holdings.reload();
    this.transactions.reload();
  }
}
