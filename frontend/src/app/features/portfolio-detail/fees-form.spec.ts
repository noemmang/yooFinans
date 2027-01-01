import { TestBed } from '@angular/core/testing';
import { TranslocoTestingModule } from '@jsverse/transloco';
import { of } from 'rxjs';
import { vi } from 'vitest';
import { Portfolio } from '../../core/api/api.models';
import { PortfoliosApi } from '../../core/api/portfolios-api';
import { FeesForm } from './fees-form';

// Un campo de comisión vacío se rellena con 0 al salir de él o al pulsar Intro
describe('FeesForm', () => {
  const updateFees = vi.fn(() => of({}));

  function setUp() {
    updateFees.mockClear();
    TestBed.configureTestingModule({
      imports: [FeesForm, TranslocoTestingModule.forRoot({ langs: { es: {} }, translocoConfig: { defaultLang: 'es' } })],
      providers: [{ provide: PortfoliosApi, useValue: { updateFees } }],
    });
    const fixture = TestBed.createComponent(FeesForm);
    fixture.componentRef.setInput('portfolio', {
      id: 1,
      fees: { buyFixed: 1, buyPercent: 2, sellFixed: 1, sellPercent: 0 },
    } as Portfolio);
    fixture.detectChanges();
    const percent: HTMLInputElement = fixture.nativeElement.querySelectorAll('input')[1];
    const type = (value: string) => {
      percent.value = value;
      percent.dispatchEvent(new Event('input'));
    };
    return { fixture, percent, type };
  }

  it('fills an emptied field with 0 when leaving it', () => {
    const { percent, type } = setUp();

    type('');
    percent.dispatchEvent(new Event('blur'));

    expect(percent.value).toBe('0');
  });

  it('sends 0 when Enter is pressed on an empty field', () => {
    const { fixture, percent, type } = setUp();

    type('');
    percent.dispatchEvent(new KeyboardEvent('keydown', { key: 'Enter' }));
    fixture.nativeElement.querySelector('form').dispatchEvent(new Event('submit'));

    expect(updateFees).toHaveBeenCalledWith(1, { buyFixed: 1, buyPercent: 0, sellFixed: 1, sellPercent: 0 });
  });
});
