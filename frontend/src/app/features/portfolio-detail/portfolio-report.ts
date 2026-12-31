import { formatDate } from '@angular/common';
import { Injectable, inject } from '@angular/core';
import { TranslocoService } from '@jsverse/transloco';
import { firstValueFrom } from 'rxjs';
import { AnalyticsApi } from '../../core/api/analytics-api';
import { Instrument, Portfolio, Transaction } from '../../core/api/api.models';
import { TradingApi } from '../../core/api/trading-api';
import { ReportData, reportSections } from './report-content';

// Genera y descarga en el navegador el informe PDF de una cartera
@Injectable({ providedIn: 'root' })
export class PortfolioReport {
  private readonly analyticsApi = inject(AnalyticsApi);
  private readonly tradingApi = inject(TradingApi);
  private readonly transloco = inject(TranslocoService);

  // Pide las cifras al momento, para que el informe incluya las últimas operaciones
  async download(portfolio: Portfolio, instruments: Instrument[]): Promise<void> {
    const data = await this.load(portfolio, instruments);
    const lang = this.transloco.getActiveLang();
    const t = (key: string, params?: Record<string, unknown>) => this.transloco.translate<string>(key, params);
    const now = new Date();
    // La librería de PDF se descarga solo la primera vez que se pide un informe
    const { reportPdf } = await import('./report-pdf');
    reportPdf(portfolio.name, formatDate(now, 'medium', lang), reportSections(data, t, lang)).save(
      `yoofinans-${formatDate(now, 'yyyy-MM-dd', lang)}.pdf`,
    );
  }

  // Reúne resumen, fiscalidad e historial completo
  async load(portfolio: Portfolio, instruments: Instrument[]): Promise<ReportData> {
    const [summary, tax, transactions] = await Promise.all([
      firstValueFrom(this.analyticsApi.summary(portfolio.id)),
      firstValueFrom(this.analyticsApi.tax(portfolio.id)),
      this.allTransactions(portfolio.id),
    ]);
    return { portfolio, instruments, summary, tax, transactions };
  }

  // El historial llega paginado: se piden las páginas una a una
  private async allTransactions(portfolioId: number): Promise<Transaction[]> {
    const items: Transaction[] = [];
    let page = 0;
    let totalPages = 1;
    while (page < totalPages) {
      const result = await firstValueFrom(this.tradingApi.transactions(portfolioId, { page }));
      items.push(...result.items);
      totalPages = result.totalPages;
      page++;
    }
    return items;
  }
}
