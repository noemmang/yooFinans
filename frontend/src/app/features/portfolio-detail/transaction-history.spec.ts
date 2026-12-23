import { registerLocaleData } from '@angular/common';
import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import localeEs from '@angular/common/locales/es';
import { TestBed } from '@angular/core/testing';
import { TranslocoTestingModule } from '@jsverse/transloco';
import { describe, expect, it } from 'vitest';
import { TransactionHistory } from './transaction-history';

registerLocaleData(localeEs);

// Cubre la página que se pide: al filtrar y tras una operación se vuelve a la primera
describe('TransactionHistory', () => {
  function setup() {
    TestBed.configureTestingModule({
      imports: [
        TransactionHistory,
        TranslocoTestingModule.forRoot({ langs: { es: {} }, translocoConfig: { defaultLang: 'es' } }),
      ],
      providers: [provideHttpClient(), provideHttpClientTesting()],
    });
    const fixture = TestBed.createComponent(TransactionHistory);
    fixture.componentRef.setInput('portfolioId', 3);
    fixture.componentRef.setInput('instruments', []);
    const http = TestBed.inject(HttpTestingController);
    // Ejecuta los efectos pendientes y comprueba la última petición
    const expectRequest = (query: string) => {
      fixture.detectChanges();
      http.expectOne(`/api/portfolios/3/transactions?${query}`);
    };
    return { fixture, component: fixture.componentInstance, expectRequest };
  }

  it('goes back to the first page when a filter changes', () => {
    const { component, expectRequest } = setup();
    expectRequest('page=0');
    component['page'].set(2);
    expectRequest('page=2');
    component['filterByType']('SELL');
    expectRequest('page=0&type=SELL');
  });

  it('asks for the first page again after a trade', () => {
    const { fixture, component, expectRequest } = setup();
    expectRequest('page=0');
    component['page'].set(1);
    expectRequest('page=1');
    fixture.componentRef.setInput('version', 1);
    expectRequest('page=0');
  });
});
