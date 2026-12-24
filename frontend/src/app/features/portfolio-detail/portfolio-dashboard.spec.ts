import { registerLocaleData } from '@angular/common';
import localeEs from '@angular/common/locales/es';
import { TestBed } from '@angular/core/testing';
import { TranslocoTestingModule } from '@jsverse/transloco';
import { describe, expect, it } from 'vitest';
import { PortfolioDashboard } from './portfolio-dashboard';

registerLocaleData(localeEs);

// Cubre que se muestran el valor, el signo de la ganancia y las posiciones que llegan del backend
describe('PortfolioDashboard', () => {
  it('shows the figures received from the API', () => {
    TestBed.configureTestingModule({
      imports: [
        PortfolioDashboard,
        TranslocoTestingModule.forRoot({ langs: { es: {} }, translocoConfig: { defaultLang: 'es' } }),
      ],
    });
    const fixture = TestBed.createComponent(PortfolioDashboard);
    fixture.componentRef.setInput('summary', {
      currency: 'EUR',
      marketValue: 1050.5,
      totalGain: 50.5,
      returnPercent: 5.05,
      positions: [{ instrumentId: 1, ticker: 'SXR8', weightPercent: 40, costWeightPercent: 35, returnPercent: -2, priceDate: '2026-12-18' }],
    });
    fixture.componentRef.setInput('evolution', { currency: 'EUR', points: [], skippedDates: [] });
    fixture.detectChanges();
    const text = (fixture.nativeElement as HTMLElement).textContent;
    expect(text).toContain('1.050,50');
    expect(text).toContain('+50,50');
    expect(text).toContain('SXR8');
  });
});
