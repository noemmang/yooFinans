import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { TestBed } from '@angular/core/testing';
import { describe, expect, it } from 'vitest';
import { PortfoliosApi } from './portfolios-api';

// Cubre las rutas y métodos del cliente HTTP de carteras
describe('PortfoliosApi', () => {
  function setup() {
    TestBed.configureTestingModule({ providers: [provideHttpClient(), provideHttpClientTesting()] });
    return { api: TestBed.inject(PortfoliosApi), http: TestBed.inject(HttpTestingController) };
  }

  it('requests the portfolios with GET /api/portfolios', () => {
    const { api, http } = setup();
    api.list().subscribe();
    const req = http.expectOne('/api/portfolios');
    expect(req.request.method).toBe('GET');
    req.flush([]);
    http.verify();
  });

  it('creates a portfolio with POST and the name and initial cash in the body', () => {
    const { api, http } = setup();
    api.create({ name: 'Long term', initialCash: 1500.5 }).subscribe();
    const req = http.expectOne('/api/portfolios');
    expect(req.request.method).toBe('POST');
    expect(req.request.body).toEqual({ name: 'Long term', initialCash: 1500.5 });
    req.flush({});
    http.verify();
  });

  it('reads one portfolio and replaces its fees with PUT', () => {
    const { api, http } = setup();
    const fees = { buyFixed: 1, buyPercent: 0, sellFixed: 1, sellPercent: 0.25 };
    api.get(3).subscribe();
    expect(http.expectOne('/api/portfolios/3').request.method).toBe('GET');
    api.updateFees(3, fees).subscribe();
    const req = http.expectOne('/api/portfolios/3/fees');
    expect(req.request.method).toBe('PUT');
    expect(req.request.body).toEqual(fees);
  });
});
