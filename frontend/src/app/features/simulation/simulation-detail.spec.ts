import { provideHttpClient } from '@angular/common/http';
import { provideHttpClientTesting } from '@angular/common/http/testing';
import { TestBed } from '@angular/core/testing';
import { ActivatedRoute, Router, convertToParamMap, provideRouter } from '@angular/router';
import { TranslocoTestingModule } from '@jsverse/transloco';
import { describe, expect, it, vi } from 'vitest';
import { SimulationDetail } from './simulation-detail';
import { SimulationDraft } from './simulation-draft';

// Cubre que la simulación sin guardar se descarta al salir y que sin ella se vuelve a la lista
describe('SimulationDetail without saving', () => {
  function setup() {
    TestBed.configureTestingModule({
      imports: [SimulationDetail, TranslocoTestingModule.forRoot({ langs: { es: {} }, translocoConfig: { defaultLang: 'es' } })],
      providers: [
        provideHttpClient(),
        provideHttpClientTesting(),
        provideRouter([]),
        { provide: ActivatedRoute, useValue: { snapshot: { paramMap: convertToParamMap({}) } } },
      ],
    });
    return {
      draft: TestBed.inject(SimulationDraft),
      navigate: vi.spyOn(TestBed.inject(Router), 'navigateByUrl').mockResolvedValue(true),
    };
  }

  it('forgets the draft when leaving', () => {
    const { draft, navigate } = setup();
    draft.setup.set({ amount: 100, frequency: 'MONTHLY', from: '2026-01-01', to: '', feeFixed: 0, feePercent: 0, weights: [] });

    TestBed.createComponent(SimulationDetail).destroy();

    expect(draft.setup()).toBeUndefined();
    expect(navigate).not.toHaveBeenCalled();
  });

  it('goes back to the list when there is nothing to show', () => {
    const { navigate } = setup();

    TestBed.createComponent(SimulationDetail);

    expect(navigate).toHaveBeenCalledWith('/simulation', { replaceUrl: true });
  });
});
