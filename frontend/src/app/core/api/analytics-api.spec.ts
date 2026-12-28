import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { TestBed } from '@angular/core/testing';
import { describe, expect, it } from 'vitest';
import { AnalyticsApi } from './analytics-api';

// Cubre las rutas del cliente HTTP de análisis
describe('AnalyticsApi', () => {
  it('reads the summary and the evolution of a portfolio', () => {
    TestBed.configureTestingModule({ providers: [provideHttpClient(), provideHttpClientTesting()] });
    const api = TestBed.inject(AnalyticsApi);
    const http = TestBed.inject(HttpTestingController);
    api.summary(3).subscribe();
    api.evolution(3).subscribe();
    api.instrumentEvolution(3).subscribe();
    expect(http.expectOne('/api/portfolios/3/summary').request.method).toBe('GET');
    expect(http.expectOne('/api/portfolios/3/evolution').request.method).toBe('GET');
    expect(http.expectOne('/api/portfolios/3/evolution/instruments').request.method).toBe('GET');
  });
});
