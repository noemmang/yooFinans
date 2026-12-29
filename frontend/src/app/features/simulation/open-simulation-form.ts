import { MatDialog } from '@angular/material/dialog';
import { Observable, filter } from 'rxjs';
import { SimulationRequest } from '../../core/api/api.models';
import { SimulationForm } from './simulation-form';

// Abre el formulario y emite solo si se pide simular
export function openSimulationForm(dialog: MatDialog, previous?: SimulationRequest): Observable<SimulationRequest> {
  return dialog
    .open(SimulationForm, { data: { previous }, width: '720px', maxWidth: '94vw', maxHeight: '96vh' })
    .afterClosed()
    .pipe(filter((request): request is SimulationRequest => !!request));
}
