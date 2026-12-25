import { Component, computed, inject, signal } from '@angular/core';
import { rxResource } from '@angular/core/rxjs-interop';
import { MatDialog } from '@angular/material/dialog';
import { MatProgressBarModule } from '@angular/material/progress-bar';
import { Router } from '@angular/router';
import { TranslocoDirective } from '@jsverse/transloco';
import { errorCodeOf } from '../../core/api/api-error';
import { SavedSimulation } from '../../core/api/api.models';
import { InstrumentsApi } from '../../core/api/instruments-api';
import { SimulationsApi } from '../../core/api/simulations-api';
import { confirmDelete } from '../../shared/confirm-dialog/confirm-dialog';
import { openSimulationForm } from './open-simulation-form';
import { SimulationCard } from './simulation-card';
import { SimulationDraft } from './simulation-draft';
import { Icon } from '../../shared/icon/icon';

// Pantalla de simulaciones: solo las tarjetas guardadas y la de «+»; cada una se abre en su propia pantalla
@Component({
  selector: 'app-simulation-list',
  imports: [Icon, MatProgressBarModule, SimulationCard, TranslocoDirective],
  templateUrl: './simulation-list.html',
  styleUrls: ['../../shared/card-grid.scss', './simulation-list.scss'],
})
export class SimulationList {
  private readonly api = inject(SimulationsApi);
  private readonly instrumentsApi = inject(InstrumentsApi);
  private readonly dialog = inject(MatDialog);
  private readonly router = inject(Router);
  private readonly draft = inject(SimulationDraft);

  protected readonly instruments = rxResource({ stream: () => this.instrumentsApi.list() });
  protected readonly saved = rxResource({ stream: () => this.api.saved() });
  private readonly deleteError = signal<string | null>(null);

  protected readonly errorCode = computed(() => {
    const error = this.instruments.error() ?? this.saved.error();
    return error ? errorCodeOf(error) : this.deleteError();
  });

  // La simulación nueva se ve en su pantalla y no se guarda hasta que se pida
  protected create(): void {
    if (!this.instruments.hasValue()) {
      return;
    }
    openSimulationForm(this.dialog, this.instruments.value()).subscribe((setup) => {
      this.draft.setup.set(setup);
      void this.router.navigateByUrl('/simulation/new');
    });
  }

  protected delete(simulation: SavedSimulation): void {
    confirmDelete(this.dialog, {
      title: 'simulation.delete.title',
      message: 'simulation.delete.message',
      confirm: 'simulation.delete.confirm',
      params: { name: simulation.name },
    }).subscribe(() => {
      this.deleteError.set(null);
      this.api.delete(simulation.id).subscribe({
        next: () => this.saved.reload(),
        error: (error: unknown) => {
          this.deleteError.set(errorCodeOf(error));
          this.saved.reload();
        },
      });
    });
  }
}
