import { Component, DestroyRef, computed, inject } from '@angular/core';
import { rxResource } from '@angular/core/rxjs-interop';
import { MatButtonModule } from '@angular/material/button';
import { MatDialog } from '@angular/material/dialog';
import { MatProgressBarModule } from '@angular/material/progress-bar';
import { ActivatedRoute, Router } from '@angular/router';
import { TranslocoDirective } from '@jsverse/transloco';
import { errorCodeOf } from '../../core/api/api-error';
import { SavedSimulation, SimulationRequest } from '../../core/api/api.models';
import { SimulationsApi } from '../../core/api/simulations-api';
import { openSimulationForm } from './open-simulation-form';
import { SaveSimulationForm } from './save-simulation-form';
import { SimulationDraft } from './simulation-draft';
import { SimulationResultView } from './simulation-result';
import { SIMULATIONS } from './simulation-types';

// Detalle de una simulación: la guardada de la ruta o, en /simulation/new, la que está sin guardar
@Component({
  selector: 'app-simulation-detail',
  imports: [MatButtonModule, MatProgressBarModule, SimulationResultView, TranslocoDirective],
  templateUrl: './simulation-detail.html',
  styleUrl: './simulation-detail.scss',
})
export class SimulationDetail {
  private readonly api = inject(SimulationsApi);
  private readonly dialog = inject(MatDialog);
  private readonly router = inject(Router);
  private readonly draft = inject(SimulationDraft);

  // Sin id es la simulación sin guardar
  private readonly id = Number(inject(ActivatedRoute).snapshot.paramMap.get('id')) || null;
  protected readonly unsaved = this.id === null;

  private readonly saved = rxResource({
    params: () => this.id ?? undefined,
    stream: () => this.api.saved(),
  });
  private readonly calculated = rxResource({
    params: () => (this.unsaved ? this.draft.request() : undefined),
    stream: ({ params }) => this.api.calculate(params),
  });

  private readonly found = computed(() =>
    this.saved.hasValue() ? this.saved.value().find((s) => s.id === this.id) : undefined,
  );

  protected readonly result = computed(() => {
    if (!this.unsaved) {
      return this.found()?.result;
    }
    return this.calculated.hasValue() ? this.calculated.value() : undefined;
  });

  protected readonly loading = computed(() => this.saved.isLoading() || this.calculated.isLoading());

  protected readonly errorCode = computed(() => {
    const error = this.saved.error() ?? this.calculated.error();
    if (error) {
      return errorCodeOf(error);
    }
    return !this.unsaved && this.saved.hasValue() && !this.found() ? 'SIMULATION_NOT_FOUND' : null;
  });

  // Al salir se olvida lo que no se guardó; si se recarga la página ya no hay nada que enseñar
  constructor() {
    if (this.unsaved) {
      if (!this.draft.request()) {
        void this.router.navigateByUrl('/simulation', { replaceUrl: true });
      }
      inject(DestroyRef).onDestroy(() => this.draft.request.set(undefined));
    }
  }

  // Cambiar una guardada no la pisa: abre una copia sin guardar
  protected edit(): void {
    const saved = this.found();
    openSimulationForm(this.dialog, saved ? this.requestOf(saved) : this.draft.request()).subscribe((request) => {
      this.draft.request.set(request);
      if (!this.unsaved) {
        void this.router.navigateByUrl('/simulation/new');
      }
    });
  }

  // Al guardar pasa a ser una simulación con su propia dirección
  protected save(): void {
    this.dialog
      .open(SaveSimulationForm, { data: this.draft.request(), width: '440px', maxWidth: '94vw' })
      .afterClosed()
      .subscribe((saved?: SavedSimulation | '') => {
        if (saved) {
          void this.router.navigate(['/simulation', saved.id], { replaceUrl: true });
        }
      });
  }

  private requestOf(saved: SavedSimulation): SimulationRequest {
    return { [SIMULATIONS[saved.type].requestKey]: saved.input };
  }
}
