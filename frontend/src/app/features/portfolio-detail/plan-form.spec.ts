import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { TestBed } from '@angular/core/testing';
import { TranslocoTestingModule } from '@jsverse/transloco';
import { describe, expect, it } from 'vitest';
import { PlanForm } from './plan-form';

// Cubre que solo se envía un formulario válido, una vez y con los datos elegidos
describe('PlanForm', () => {
  it('sends a valid plan only once', () => {
    TestBed.configureTestingModule({
      imports: [PlanForm, TranslocoTestingModule.forRoot({ langs: { es: {} }, translocoConfig: { defaultLang: 'es' } })],
      providers: [provideHttpClient(), provideHttpClientTesting()],
    });
    const fixture = TestBed.createComponent(PlanForm);
    fixture.componentRef.setInput('portfolioId', 3);
    fixture.componentRef.setInput('instruments', []);
    const component = fixture.componentInstance;
    const http = TestBed.inject(HttpTestingController);

    component['submit']();
    http.expectNone('/api/portfolios/3/plans');

    const plan = { instrumentId: 1, amount: 200, every: 2, frequency: 'WEEKS' as const, startDate: '2026-12-01' };
    component['form'].setValue(plan);
    component['submit']();
    component['submit']();

    const request = http.expectOne('/api/portfolios/3/plans');
    expect(request.request.method).toBe('POST');
    expect(request.request.body).toEqual(plan);
  });
});
