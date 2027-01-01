import { registerLocaleData } from '@angular/common';
import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import localeEs from '@angular/common/locales/es';
import { TestBed } from '@angular/core/testing';
import { Router, provideRouter } from '@angular/router';
import { TranslocoTestingModule } from '@jsverse/transloco';
import { describe, expect, it, vi } from 'vitest';
import { NotificationBell } from './notification-bell';

// El aviso formatea importe y fecha en español: el test registra el locale por sí mismo, sin depender de otros
registerLocaleData(localeEs);

// Cubre abrir el panel, pulsar un aviso y cerrar al pulsar fuera
describe('NotificationBell', () => {
  it('opens the panel, goes to the related screen and closes on outside click', () => {
    TestBed.configureTestingModule({
      imports: [NotificationBell, TranslocoTestingModule.forRoot({ langs: { es: {} }, translocoConfig: { defaultLang: 'es' } })],
      providers: [provideHttpClient(), provideHttpClientTesting(), provideRouter([])],
    });
    const navigate = vi.spyOn(TestBed.inject(Router), 'navigateByUrl').mockResolvedValue(true);
    const fixture = TestBed.createComponent(NotificationBell);
    const element: HTMLElement = fixture.nativeElement;
    const http = TestBed.inject(HttpTestingController);
    fixture.detectChanges();

    element.querySelector<HTMLButtonElement>('.trigger')!.click();
    http.expectOne('/api/notifications?page=0').flush({
      items: [{ id: 1, type: 'PLAN_EXECUTED', ticker: 'SXR8', portfolioId: 7, eventDate: '2026-12-23', price: null,
        targetPrice: null, amount: 200, purchases: 1, read: true, createdAt: '2026-12-23T19:00:00Z' }],
      page: 0,
      totalPages: 1,
    });
    http.expectOne('/api/instruments').flush([]);
    fixture.detectChanges();
    element.querySelector<HTMLButtonElement>('.item')!.click();
    expect(navigate).toHaveBeenCalledWith('/portfolios/7');

    // Un aviso de precio lleva a la ficha del instrumento
    element.querySelector<HTMLButtonElement>('.trigger')!.click();
    http.expectOne('/api/instruments').flush([{ id: 3, ticker: 'SXR8', name: 'S&P 500' }]);
    http.expectOne('/api/notifications?page=0').flush({
      items: [{ id: 2, type: 'PRICE_ABOVE', ticker: 'SXR8', portfolioId: null, eventDate: '2026-12-30', price: 755,
        targetPrice: 700, amount: null, purchases: null, read: true, createdAt: '2026-12-30T19:00:00Z' }],
      page: 0,
      totalPages: 1,
    });
    fixture.detectChanges();
    element.querySelector<HTMLButtonElement>('.item')!.click();
    expect(navigate).toHaveBeenCalledWith('/market/3');

    // Un precio corregido también lleva a la ficha; el catálogo ya está cargado
    element.querySelector<HTMLButtonElement>('.trigger')!.click();
    http.expectOne('/api/notifications?page=0').flush({
      items: [{ id: 3, type: 'PRICE_CORRECTED', ticker: 'SXR8', portfolioId: null, eventDate: '2026-12-03', price: 739.66,
        targetPrice: null, previousPrice: 738.36, amount: null, purchases: 1, read: true, createdAt: '2026-12-30T19:00:00Z' }],
      page: 0,
      totalPages: 1,
    });
    fixture.detectChanges();
    element.querySelector<HTMLButtonElement>('.item')!.click();
    expect(navigate).toHaveBeenLastCalledWith('/market/3');

    element.querySelector<HTMLButtonElement>('.trigger')!.click();
    document.body.click();
    fixture.detectChanges();
    expect(element.querySelector('.panel')).toBeNull();
  });
});
