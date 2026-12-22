import { CurrencyPipe, DatePipe, DecimalPipe } from '@angular/common';
import { Component, TemplateRef, computed, inject } from '@angular/core';
import { rxResource } from '@angular/core/rxjs-interop';
import { MatButtonModule } from '@angular/material/button';
import { MatCardModule } from '@angular/material/card';
import { MatDialog, MatDialogModule } from '@angular/material/dialog';
import { MatProgressBarModule } from '@angular/material/progress-bar';
import { ActivatedRoute, RouterLink } from '@angular/router';
import { TranslocoDirective } from '@jsverse/transloco';
import { AnalyticsApi } from '../../core/api/analytics-api';
import { errorCodeOf } from '../../core/api/api-error';
import { InstrumentsApi } from '../../core/api/instruments-api';
import { PortfoliosApi } from '../../core/api/portfolios-api';
import { TradingApi } from '../../core/api/trading-api';
import { LanguageService } from '../../core/i18n/language.service';
import { FeesForm } from './fees-form';
import { PortfolioDashboard } from './portfolio-dashboard';
import { TradeForm } from './trade-form';

// Pantalla de una cartera: dashboard e historial; operar y comisiones se abren en ventanas emergentes
@Component({
  selector: 'app-portfolio-detail',
  imports: [
    CurrencyPipe,
    DatePipe,
    DecimalPipe,
    FeesForm,
    MatButtonModule,
    MatCardModule,
    MatDialogModule,
    MatProgressBarModule,
    PortfolioDashboard,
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
  private readonly dialog = inject(MatDialog);
  private readonly instrumentsApi = inject(InstrumentsApi);
  private readonly analyticsApi = inject(AnalyticsApi);
  protected readonly language = inject(LanguageService);
  protected readonly id = Number(inject(ActivatedRoute).snapshot.paramMap.get('id'));

  protected readonly portfolio = rxResource({ stream: () => this.portfoliosApi.get(this.id) });
  protected readonly instruments = rxResource({ stream: () => this.instrumentsApi.list() });
  protected readonly holdings = rxResource({ stream: () => this.tradingApi.holdings(this.id) });
  protected readonly transactions = rxResource({ stream: () => this.tradingApi.transactions(this.id) });

  protected readonly summary = rxResource({ stream: () => this.analyticsApi.summary(this.id) });
  protected readonly evolution = rxResource({ stream: () => this.analyticsApi.evolution(this.id) });

  // Primer error de carga, como código de la API
  protected readonly errorCode = computed(() => {
    const error =
      this.portfolio.error() ??
      this.instruments.error() ??
      this.holdings.error() ??
      this.transactions.error() ??
      this.summary.error() ??
      this.evolution.error();
    return error ? errorCodeOf(error) : null;
  });

  // Ticker de cada instrumento por id, para el historial
  protected readonly tickers = computed(
    () => new Map((this.instruments.hasValue() ? this.instruments.value() : []).map((i) => [i.id, i.ticker])),
  );

  // Tras una operación vuelve a pedir al backend saldo, posiciones, historial y análisis (aquí no se calcula nada)
  protected reload(): void {
    this.portfolio.reload();
    this.holdings.reload();
    this.transactions.reload();
    this.summary.reload();
    this.evolution.reload();
  }

  protected open(content: TemplateRef<unknown>): void {
    this.dialog.open(content, { width: '720px', maxWidth: '94vw', maxHeight: '96vh' });
  }
}
