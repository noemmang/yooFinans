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
  async download(portfolio: Portfolio, instruments: Instrument[], year: number): Promise<void> {
    const data = await this.load(portfolio, instruments, year);
    const lang = this.transloco.getActiveLang();
    const t = (key: string, params?: Record<string, unknown>) => this.transloco.translate<string>(key, params);
    const now = new Date();
    // La librería de PDF se descarga solo la primera vez que se pide un informe
    const { reportPdf } = await import('./report-pdf');
    const subtitle = `${year} · ${formatDate(now, 'medium', lang)}`;
    reportPdf(portfolio.name, subtitle, reportSections(data, t, lang)).save(`yoofinans-${year}.pdf`);
  }

  // Año de la primera operación, que es la última de la última página; null si no hay ninguna
  async firstYear(portfolioId: number): Promise<number | null> {
    let result = await firstValueFrom(this.tradingApi.transactions(portfolioId, { page: 0 }));
    if (result.totalPages > 1) {
      result = await firstValueFrom(this.tradingApi.transactions(portfolioId, { page: result.totalPages - 1 }));
    }
    const first = result.items.at(-1);
    return first ? Number(first.executionDate.slice(0, 4)) : null;
  }

  // Reúne los datos del año elegido; de un año pasado el resumen es el de su última sesión
  async load(portfolio: Portfolio, instruments: Instrument[], year: number): Promise<ReportData> {
    const past = year < new Date().getFullYear();
    const [summary, tax, transactions, evolution] = await Promise.all([
      firstValueFrom(this.analyticsApi.summary(portfolio.id)),
      firstValueFrom(this.analyticsApi.tax(portfolio.id)),
      this.allTransactions(portfolio.id),
      past ? firstValueFrom(this.analyticsApi.evolution(portfolio.id)) : null,
    ]);
    return {
      year,
      portfolio,
      instruments,
      summary,
      yearEnd: evolution ? (evolution.points.filter((p) => p.date <= `${year}-12-31`).at(-1) ?? null) : undefined,
      tax: { ...tax, years: tax.years.filter((y) => y.year === year) },
      transactions: transactions.filter((tx) => tx.executionDate.startsWith(`${year}-`)),
    };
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
