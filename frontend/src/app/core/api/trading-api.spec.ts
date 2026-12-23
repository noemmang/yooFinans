import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { TestBed } from '@angular/core/testing';
import { describe, expect, it } from 'vitest';
import { TradingApi } from './trading-api';

// Cubre las rutas, métodos y cuerpos del cliente HTTP de operaciones
describe('TradingApi', () => {
  function setup() {
    TestBed.configureTestingModule({ providers: [provideHttpClient(), provideHttpClientTesting()] });
    return { api: TestBed.inject(TradingApi), http: TestBed.inject(HttpTestingController) };
  }

  it('posts buys and sells with their bodies', () => {
    const { api, http } = setup();
    api.buy(3, { instrumentId: 1, amount: 100 }).subscribe();
    const buy = http.expectOne('/api/portfolios/3/transactions/buy');
    expect(buy.request.method).toBe('POST');
    expect(buy.request.body).toEqual({ instrumentId: 1, amount: 100 });
    api.sell(3, { instrumentId: 1, shares: 0.5, tradeDate: '2026-12-18' }).subscribe();
    const sell = http.expectOne('/api/portfolios/3/transactions/sell');
    expect(sell.request.body).toEqual({ instrumentId: 1, shares: 0.5, tradeDate: '2026-12-18' });
  });

  it('sends the history filters as query parameters', () => {
    const { api, http } = setup();
    api.transactions(3, { page: 2, type: 'SELL', instrumentId: 1 }).subscribe();
    http.expectOne('/api/portfolios/3/transactions?page=2&type=SELL&instrumentId=1');
  });

  it('reads the history and the holdings', () => {
    const { api, http } = setup();
    api.transactions(3, { page: 0 }).subscribe();
    api.holdings(3).subscribe();
    expect(http.expectOne('/api/portfolios/3/transactions?page=0').request.method).toBe('GET');
    expect(http.expectOne('/api/portfolios/3/holdings').request.method).toBe('GET');
  });
});
