import { registerLocaleData } from '@angular/common';
import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import localeEs from '@angular/common/locales/es';
import { TestBed } from '@angular/core/testing';
import { TranslocoTestingModule } from '@jsverse/transloco';
import { describe, expect, it } from 'vitest';
import { TradeForm } from './trade-form';

registerLocaleData(localeEs);

// Cubre que una compra se envía una sola vez y que un fallo sin respuesta recarga los datos
describe('TradeForm', () => {
  function setup() {
    TestBed.configureTestingModule({
      imports: [
        TradeForm,
        TranslocoTestingModule.forRoot({ langs: { es: {} }, translocoConfig: { defaultLang: 'es' } }),
      ],
      providers: [provideHttpClient(), provideHttpClientTesting()],
    });
    const fixture = TestBed.createComponent(TradeForm);
    fixture.componentRef.setInput('portfolioId', 3);
    fixture.componentRef.setInput('instruments', []);
    fixture.componentRef.setInput('holdings', []);
    fixture.detectChanges();
    const component = fixture.componentInstance;
    component['form'].patchValue({ instrumentId: 1, amount: 100 });
    return { component, http: TestBed.inject(HttpTestingController) };
  }

  it('sends only one request when submitted twice', () => {
    const { component, http } = setup();
    component['submit']();
    component['submit']();
    const req = http.expectOne('/api/portfolios/3/transactions/buy');
    expect(req.request.body).toEqual({ instrumentId: 1, amount: 100 });
  });

  it('asks to reload when the result of the trade is unknown', () => {
    const { component, http } = setup();
    let reloads = 0;
    component.traded.subscribe(() => reloads++);
    component['submit']();
    http.expectOne('/api/portfolios/3/transactions/buy').error(new ProgressEvent('error'));
    expect(reloads).toBe(1);
    expect(component['errorCode']()).toBe('UNKNOWN');
  });

  it('allows buying on any day with a reliable price since the first one', async () => {
    const { component, http } = setup();
    TestBed.tick();
    http.expectOne('/api/instruments/1/prices').flush([
      { date: '2025-12-30', validationStatus: 'VALID' },
      { date: '2026-06-01', validationStatus: 'SUSPECT' },
      { date: '2026-12-23', validationStatus: 'VALID' },
    ]);
    await new Promise((resolve) => setTimeout(resolve));
    expect(component['days']()).toEqual(['2025-12-30', '2026-12-23']);
  });

  it('places an order when a fund is bought without a date', () => {
    const { component, http } = setup();
    Object.defineProperty(component, 'isOrder', { value: () => true });
    component['submit']();
    http.expectOne('/api/portfolios/3/orders/buy');
  });

  it('places a transfer order between two funds', () => {
    const { component, http } = setup();
    component['setMode']('TRANSFER');
    component['setSellBy']('percent');
    component['form'].patchValue({ instrumentId: 1, toInstrumentId: 2, percent: 100 });
    Object.defineProperty(component, 'isOrder', { value: () => true });
    component['submit']();
    const req = http.expectOne('/api/portfolios/3/orders/transfer');
    expect(req.request.body).toEqual({ fromInstrumentId: 1, toInstrumentId: 2, percent: 100 });
  });
});
