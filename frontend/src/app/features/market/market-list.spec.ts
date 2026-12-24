import { registerLocaleData } from '@angular/common';
import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import localeEs from '@angular/common/locales/es';
import { TestBed } from '@angular/core/testing';
import { provideRouter } from '@angular/router';
import { TranslocoTestingModule } from '@jsverse/transloco';
import { describe, expect, it } from 'vitest';
import { MarketInstrument } from '../../core/api/api.models';
import { DEFAULT_FILTERS, filterMarket } from './market-filters';
import { MarketList } from './market-list';

registerLocaleData(localeEs);

const item = (instrumentId: number, ticker: string, name: string, monthChange: number | null): MarketInstrument => ({
  instrumentId, ticker, name, monthChange, isin: `IE000000000${instrumentId}`, instrumentType: 'ETF', trackedIndex: null,
  exchangeMic: 'XETR', issuer: 'iShares', currency: 'EUR', lastDate: '2026-12-23', lastClose: 100, dayChange: null,
  quarterChange: null,
});

const items = [item(1, 'AAA', 'Índice mundial', -2), item(2, 'BBB', 'Bolsa americana', 3), item(3, 'CCC', 'Sin histórico', null)];

// Cubre búsqueda sin tildes, filtro por tendencia, orden y enlace de cada fila
describe('Market', () => {
  const tickers = (change: object) => filterMarket(items, { ...DEFAULT_FILTERS, ...change }).map((i) => i.ticker);

  it('searches ignoring accents and filters by trend', () => {
    expect(tickers({ text: 'indice' })).toEqual(['AAA']);
    expect(tickers({ trend: 'up' })).toEqual(['BBB']);
    expect(tickers({ type: 'FUND' })).toEqual([]);
  });

  it('sorts by change leaving instruments without data at the end', () => {
    expect(tickers({ sort: 'best' })).toEqual(['BBB', 'AAA', 'CCC']);
    expect(tickers({ sort: 'worst' })).toEqual(['AAA', 'BBB', 'CCC']);
  });

  it('renders a link to the detail of each instrument', async () => {
    TestBed.configureTestingModule({
      imports: [MarketList, TranslocoTestingModule.forRoot({ langs: { es: {} }, translocoConfig: { defaultLang: 'es' } })],
      providers: [provideHttpClient(), provideHttpClientTesting(), provideRouter([])],
    });
    const fixture = TestBed.createComponent(MarketList);
    fixture.detectChanges();
    TestBed.inject(HttpTestingController).expectOne('/api/instruments/market').flush(items);
    await fixture.whenStable();

    const links = [...(fixture.nativeElement as HTMLElement).querySelectorAll('a')].map((a) => a.getAttribute('href'));
    expect(links).toEqual(['/market/2', '/market/1', '/market/3']);
  });
});
