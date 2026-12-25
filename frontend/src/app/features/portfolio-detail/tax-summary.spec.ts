import { registerLocaleData } from '@angular/common';
import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import localeEs from '@angular/common/locales/es';
import { TestBed } from '@angular/core/testing';
import { TranslocoTestingModule } from '@jsverse/transloco';
import { describe, expect, it } from 'vitest';
import { TaxReport } from '../../core/api/api.models';
import { TaxSummary } from './tax-summary';

registerLocaleData(localeEs);

// Cubre que se muestra la cifra que llega del backend y el aviso cuando no hay ventas
describe('TaxSummary', () => {
  async function render(report: TaxReport): Promise<string> {
    TestBed.configureTestingModule({
      imports: [TaxSummary, TranslocoTestingModule.forRoot({ langs: { es: {} }, translocoConfig: { defaultLang: 'es' } })],
      providers: [provideHttpClient(), provideHttpClientTesting()],
    });
    const fixture = TestBed.createComponent(TaxSummary);
    fixture.componentRef.setInput('portfolioId', 3);
    fixture.detectChanges();
    TestBed.inject(HttpTestingController).expectOne('/api/portfolios/3/tax').flush(report);
    await fixture.whenStable();
    fixture.detectChanges();
    return fixture.nativeElement.textContent;
  }

  it('shows the estimated tax sent by the backend', async () => {
    const year = {
      year: 2026, closed: false, provisionalRules: false, gains: 100, losses: 0, netResult: 100,
      appliedPriorLosses: 0, taxableBase: 100, estimatedTax: 19, pendingLosses: 0, sales: [],
    };

    const text = await render({ currency: 'EUR', pendingDeferredLoss: 0, years: [year] });

    expect(text).toContain('19,00');
  });

  it('explains that there is no tax without sales', async () => {
    const text = await render({ currency: 'EUR', pendingDeferredLoss: 0, years: [] });

    expect(text).toContain('tax.empty');
  });
});
