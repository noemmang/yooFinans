import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { TestBed } from '@angular/core/testing';
import { describe, expect, it } from 'vitest';
import { InstrumentsApi } from './instruments-api';

describe('InstrumentsApi', () => {
  function setup() {
    TestBed.configureTestingModule({ providers: [provideHttpClient(), provideHttpClientTesting()] });
    return { api: TestBed.inject(InstrumentsApi), http: TestBed.inject(HttpTestingController) };
  }

  it('pide el catálogo en /api/instruments', () => {
    const { api, http } = setup();
    api.list().subscribe();
    const req = http.expectOne('/api/instruments');
    expect(req.request.method).toBe('GET');
    req.flush([]);
    http.verify();
  });

  it('pide los precios sin parámetros cuando no hay rango', () => {
    const { api, http } = setup();
    api.prices(1).subscribe();
    const req = http.expectOne('/api/instruments/1/prices');
    expect(req.request.params.keys()).toEqual([]);
    req.flush([]);
    http.verify();
  });

  it('envía from y to cuando se indican', () => {
    const { api, http } = setup();
    api.prices(2, '2026-01-01', '2026-12-02').subscribe();
    const req = http.expectOne((r) => r.url === '/api/instruments/2/prices');
    expect(req.request.params.get('from')).toBe('2026-01-01');
    expect(req.request.params.get('to')).toBe('2026-12-02');
    req.flush([]);
    http.verify();
  });

  it('reuses the market response and asks again after an error', () => {
    const { api, http } = setup();
    api.market().subscribe({ error: () => undefined });
    http.expectOne('/api/instruments/market').flush(null, { status: 500, statusText: 'Error' });
    api.market().subscribe();
    api.market().subscribe();
    http.expectOne('/api/instruments/market').flush([]);
    api.market().subscribe();
    http.verify();
  });
});
