import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { TestBed } from '@angular/core/testing';
import { describe, expect, it } from 'vitest';
import { SimulationsApi } from './simulations-api';

// Cubre las rutas de calcular y guardar
describe('SimulationsApi', () => {
  it('posts to calculate and saves with the name', () => {
    TestBed.configureTestingModule({ providers: [provideHttpClient(), provideHttpClientTesting()] });
    const http = TestBed.inject(HttpTestingController);
    const api = TestBed.inject(SimulationsApi);
    const request = { compound: { years: 1 } };

    api.calculate(request).subscribe();
    api.save('Plan', request).subscribe();

    expect(http.expectOne('/api/simulations/calculate').request.body).toEqual(request);
    expect(http.expectOne('/api/simulations').request.body).toEqual({ name: 'Plan', simulation: request });
    http.verify();
  });
});
