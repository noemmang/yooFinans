import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { TestBed } from '@angular/core/testing';
import { describe, expect, it } from 'vitest';
import { SimulationsApi } from './simulations-api';

// Cubre la ruta y el método del cliente de simulaciones
describe('SimulationsApi', () => {
  it('posts the request to /api/simulations/periodic', () => {
    TestBed.configureTestingModule({ providers: [provideHttpClient(), provideHttpClientTesting()] });
    const http = TestBed.inject(HttpTestingController);
    const request = { amount: 100, frequency: 'WEEKLY' as const, from: '2026-08-01', feeFixed: 0, feePercent: 0, allocations: [] };
    TestBed.inject(SimulationsApi).periodic(request).subscribe();
    const sent = http.expectOne('/api/simulations/periodic');
    expect(sent.request.method).toBe('POST');
    expect(sent.request.body).toEqual(request);
    http.verify();
  });
});
