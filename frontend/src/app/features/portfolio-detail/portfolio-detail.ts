import { Component, TemplateRef, computed, inject, signal } from '@angular/core';
import { rxResource } from '@angular/core/rxjs-interop';
import { MatButtonModule } from '@angular/material/button';
import { MatCardModule } from '@angular/material/card';
import { MatDialog, MatDialogModule } from '@angular/material/dialog';
import { MatMenuModule } from '@angular/material/menu';
import { MatProgressBarModule } from '@angular/material/progress-bar';
import { ActivatedRoute } from '@angular/router';
import { TranslocoDirective } from '@jsverse/transloco';
import { AnalyticsApi } from '../../core/api/analytics-api';
import { errorCodeOf } from '../../core/api/api-error';
import { InstrumentsApi } from '../../core/api/instruments-api';
import { PortfoliosApi } from '../../core/api/portfolios-api';
import { TradingApi } from '../../core/api/trading-api';
import { Viewport } from '../../core/layout/viewport';
import { Icon } from '../../shared/icon/icon';
import { FeesForm } from './fees-form';
import { FundOrders } from './fund-orders';
import { InvestmentPlans } from './investment-plans';
import { PortfolioDashboard } from './portfolio-dashboard';
import { ReportForm } from './report-form';
import { TaxSummary } from './tax-summary';
import { TradeForm } from './trade-form';
import { TransactionHistory } from './transaction-history';

// Pantalla de una cartera: dashboard e historial; operar y comisiones se abren en ventanas emergentes
@Component({
  selector: 'app-portfolio-detail',
  imports: [
    FeesForm,
    FundOrders,
    Icon,
    InvestmentPlans,
    MatButtonModule,
    MatCardModule,
    MatDialogModule,
    MatMenuModule,
    MatProgressBarModule,
    PortfolioDashboard,
    ReportForm,
    TaxSummary,
    TradeForm,
    TransactionHistory,
    TranslocoDirective,
  ],
  templateUrl: './portfolio-detail.html',
  styleUrl: './portfolio-detail.scss',
})
export class PortfolioDetail {
  private readonly portfoliosApi = inject(PortfoliosApi);
  protected readonly viewport = inject(Viewport);
  private readonly tradingApi = inject(TradingApi);
  private readonly dialog = inject(MatDialog);
  private readonly instrumentsApi = inject(InstrumentsApi);
  private readonly analyticsApi = inject(AnalyticsApi);
  protected readonly id = Number(inject(ActivatedRoute).snapshot.paramMap.get('id'));

  protected readonly portfolio = rxResource({ stream: () => this.portfoliosApi.get(this.id) });
  protected readonly instruments = rxResource({ stream: () => this.instrumentsApi.list() });
  protected readonly holdings = rxResource({ stream: () => this.tradingApi.holdings(this.id) });
  // Aumenta tras cada operación para que el historial se vuelva a pedir
  protected readonly version = signal(0);

  protected readonly summary = rxResource({ stream: () => this.analyticsApi.summary(this.id) });
  protected readonly evolution = rxResource({ stream: () => this.analyticsApi.evolution(this.id) });

  // Primer error de carga, como código de la API
  protected readonly errorCode = computed(() => {
    const error =
      this.portfolio.error() ??
      this.instruments.error() ??
      this.holdings.error() ??
      this.summary.error() ??
      this.evolution.error();
    return error ? errorCodeOf(error) : null;
  });

  // Tras una operación vuelve a pedir al backend posiciones, historial y análisis (aquí no se calcula nada)
  protected reload(): void {
    this.portfolio.reload();
    this.holdings.reload();
    this.version.update((v) => v + 1);
    this.summary.reload();
    this.evolution.reload();
  }

  protected open(content: TemplateRef<unknown>): void {
    this.dialog.open(content, { width: '720px', maxWidth: '94vw', maxHeight: '96vh' });
  }
}
