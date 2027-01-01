import { registerLocaleData } from '@angular/common';
import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import localeEs from '@angular/common/locales/es';
import { TestBed } from '@angular/core/testing';
import { TranslocoTestingModule } from '@jsverse/transloco';
import { describe, expect, it } from 'vitest';
import { Portfolio, Transaction } from '../../core/api/api.models';
import { PortfolioReport } from './portfolio-report';
import { ReportData, reportSections } from './report-content';

registerLocaleData(localeEs);

const portfolio = { id: 3, name: 'Cartera', currency: 'EUR' } as Portfolio;
const transaction = {
  id: 1, instrumentId: 7, type: 'BUY', executionDate: `${new Date().getFullYear()}-01-01`, price: 10, shares: 2,
  grossAmount: 20, fee: 1, currency: 'EUR',
} as Transaction;

// Cubre que el informe lleva el historial completo, las cifras del backend y el aviso fiscal
describe('portfolio report', () => {
  it('asks for every page of the history', async () => {
    TestBed.configureTestingModule({
      imports: [TranslocoTestingModule.forRoot({ langs: { es: {} } })],
      providers: [provideHttpClient(), provideHttpClientTesting()],
    });
    const http = TestBed.inject(HttpTestingController);
    const loading = TestBed.inject(PortfolioReport).load(portfolio, [], new Date().getFullYear());

    http.expectOne('/api/portfolios/3/summary').flush({ currency: 'EUR', positions: [] });
    http.expectOne('/api/portfolios/3/tax').flush({ currency: 'EUR', years: [] });
    http.expectOne('/api/portfolios/3/transactions?page=0').flush({ items: [transaction], totalPages: 2 });
    await new Promise((resolve) => setTimeout(resolve));
    http.expectOne('/api/portfolios/3/transactions?page=1').flush({ items: [transaction], totalPages: 2 });

    expect((await loading).transactions).toHaveLength(2);
  });

  it('keeps only the chosen year and takes its closing figures', async () => {
    TestBed.configureTestingModule({
      imports: [TranslocoTestingModule.forRoot({ langs: { es: {} } })],
      providers: [provideHttpClient(), provideHttpClientTesting()],
    });
    const http = TestBed.inject(HttpTestingController);
    const loading = TestBed.inject(PortfolioReport).load(portfolio, [], 2025);
    const point = (date: string) => ({ date, invested: 0, withdrawn: 0, marketValue: 0, gain: 0 });

    http.expectOne('/api/portfolios/3/summary').flush({ currency: 'EUR', positions: [] });
    http.expectOne('/api/portfolios/3/tax').flush({ currency: 'EUR', years: [{ year: 2026 }, { year: 2025 }] });
    http.expectOne('/api/portfolios/3/evolution').flush({ points: [point('2025-12-31'), point('2026-01-02')] });
    http.expectOne('/api/portfolios/3/transactions?page=0').flush({
      items: [{ ...transaction, executionDate: '2026-01-02' }, { ...transaction, executionDate: '2025-03-01' }],
      totalPages: 1,
    });

    const data = await loading;
    expect(data.transactions).toHaveLength(1);
    expect(data.tax.years).toHaveLength(1);
    expect(data.yearEnd?.date).toBe('2025-12-31');
  });

  it('formats the figures and always warns that the tax is an estimate', () => {
    const data: ReportData = {
      year: 2026,
      portfolio,
      instruments: [],
      transactions: [transaction],
      summary: {
        currency: 'EUR', marketValue: 1234.5, totalGain: 0, returnPercent: 0, invested: 0, withdrawn: 0,
        unrealizedGain: 0, realizedGain: 0, costBasis: 0, gainSharePercent: 0, feesPaid: 0, positions: [],
      },
      tax: { currency: 'EUR', pendingDeferredLoss: 0, years: [] },
    };

    const text = JSON.stringify(reportSections(data, (key) => key, 'es'));

    expect(text).toContain('1.234,50');
    expect(text).toContain('tax.disclaimer');
  });
});
