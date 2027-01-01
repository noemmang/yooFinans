import { TestBed } from '@angular/core/testing';
import { TranslocoTestingModule } from '@jsverse/transloco';
import { of } from 'rxjs';
import { vi } from 'vitest';
import { Portfolio } from '../../core/api/api.models';
import { PortfoliosApi } from '../../core/api/portfolios-api';
import { RenamePortfolioForm } from './rename-portfolio-form';

// El formulario parte del nombre actual y envía el nuevo sin espacios a los lados
describe('RenamePortfolioForm', () => {
  it('sends the new trimmed name', () => {
    const rename = vi.fn(() => of({}));
    TestBed.configureTestingModule({
      imports: [RenamePortfolioForm, TranslocoTestingModule.forRoot({ langs: { es: {} }, translocoConfig: { defaultLang: 'es' } })],
      providers: [{ provide: PortfoliosApi, useValue: { rename } }],
    });
    const fixture = TestBed.createComponent(RenamePortfolioForm);
    fixture.componentRef.setInput('portfolio', { id: 7, name: 'Mi cartera' } as Portfolio);
    fixture.detectChanges();
    const input: HTMLInputElement = fixture.nativeElement.querySelector('input');
    expect(input.value).toBe('Mi cartera');

    input.value = '  Jubilación ';
    input.dispatchEvent(new Event('input'));
    fixture.nativeElement.querySelector('form').dispatchEvent(new Event('submit'));

    expect(rename).toHaveBeenCalledWith(7, 'Jubilación');
  });
});
