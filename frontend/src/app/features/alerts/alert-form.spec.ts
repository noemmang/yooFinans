import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { TestBed } from '@angular/core/testing';
import { TranslocoTestingModule } from '@jsverse/transloco';
import { describe, expect, it } from 'vitest';
import { AlertForm } from './alert-form';

// Cubre que solo se envía un formulario válido, una vez y con los datos elegidos
describe('AlertForm', () => {
  it('sends a valid alert only once', () => {
    TestBed.configureTestingModule({
      imports: [AlertForm, TranslocoTestingModule.forRoot({ langs: { es: {} }, translocoConfig: { defaultLang: 'es' } })],
      providers: [provideHttpClient(), provideHttpClientTesting()],
    });
    const fixture = TestBed.createComponent(AlertForm);
    fixture.componentRef.setInput('instruments', []);
    const component = fixture.componentInstance;
    const http = TestBed.inject(HttpTestingController);

    component['submit']();
    http.expectNone('/api/alerts');

    const alert = { instrumentId: 1, direction: 'ABOVE' as const, targetPrice: 750.5 };
    component['form'].setValue(alert);
    component['submit']();
    component['submit']();

    const request = http.expectOne('/api/alerts');
    expect(request.request.body).toEqual(alert);
  });
});
