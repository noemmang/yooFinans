import { TestBed } from '@angular/core/testing';
import { TranslocoTestingModule } from '@jsverse/transloco';
import { of } from 'rxjs';
import { vi } from 'vitest';
import { SavedSimulation } from '../../core/api/api.models';
import { SimulationsApi } from '../../core/api/simulations-api';
import { RenameSimulationForm } from './rename-simulation-form';

// El formulario parte del nombre actual y envía el nuevo sin espacios a los lados
describe('RenameSimulationForm', () => {
  it('sends the new trimmed name', () => {
    const rename = vi.fn(() => of({}));
    TestBed.configureTestingModule({
      imports: [RenameSimulationForm, TranslocoTestingModule.forRoot({ langs: { es: {} }, translocoConfig: { defaultLang: 'es' } })],
      providers: [{ provide: SimulationsApi, useValue: { rename } }],
    });
    const fixture = TestBed.createComponent(RenameSimulationForm);
    fixture.componentRef.setInput('simulation', { id: 7, name: 'Mi plan' } as SavedSimulation);
    fixture.detectChanges();
    const input: HTMLInputElement = fixture.nativeElement.querySelector('input');
    expect(input.value).toBe('Mi plan');

    input.value = '  Jubilación ';
    input.dispatchEvent(new Event('input'));
    fixture.nativeElement.querySelector('form').dispatchEvent(new Event('submit'));

    expect(rename).toHaveBeenCalledWith(7, 'Jubilación');
  });
});
