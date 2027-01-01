import { Component, TemplateRef, computed, inject, signal } from '@angular/core';
import { rxResource } from '@angular/core/rxjs-interop';
import { MatDialog, MatDialogModule } from '@angular/material/dialog';
import { MatProgressBarModule } from '@angular/material/progress-bar';
import { Router } from '@angular/router';
import { TranslocoDirective } from '@jsverse/transloco';
import { errorCodeOf } from '../../core/api/api-error';
import { SavedSimulation } from '../../core/api/api.models';
import { SimulationsApi } from '../../core/api/simulations-api';
import { confirmDelete } from '../../shared/confirm-dialog/confirm-dialog';
import { openSimulationForm } from './open-simulation-form';
import { RenameSimulationForm } from './rename-simulation-form';
import { SimulationCard } from './simulation-card';
import { SimulationDraft } from './simulation-draft';
import { Icon } from '../../shared/icon/icon';

// Pantalla de simulaciones: solo las tarjetas guardadas y la de «+»; cada una se abre en su propia pantalla
@Component({
  selector: 'app-simulation-list',
  imports: [Icon, MatDialogModule, MatProgressBarModule, RenameSimulationForm, SimulationCard, TranslocoDirective],
  templateUrl: './simulation-list.html',
  styleUrls: ['../../shared/card-grid.scss', './simulation-list.scss'],
})
export class SimulationList {
  private readonly api = inject(SimulationsApi);
  private readonly dialog = inject(MatDialog);
  private readonly router = inject(Router);
  private readonly draft = inject(SimulationDraft);

  protected readonly saved = rxResource({ stream: () => this.api.saved() });
  private readonly deleteError = signal<string | null>(null);

  protected readonly errorCode = computed(() => {
    const error = this.saved.error();
    return error ? errorCodeOf(error) : this.deleteError();
  });

  // La simulación nueva se ve en su pantalla y no se guarda hasta que se pida
  protected create(): void {
    openSimulationForm(this.dialog).subscribe((request) => {
      this.draft.request.set(request);
      void this.router.navigateByUrl('/simulation/new');
    });
  }

  protected rename(content: TemplateRef<unknown>, simulation: SavedSimulation): void {
    this.dialog.open(content, { width: '440px', maxWidth: '94vw', data: simulation });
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
