import { MatDialog } from '@angular/material/dialog';
import { Observable, filter } from 'rxjs';
import { Instrument } from '../../core/api/api.models';
import { SimulationForm } from './simulation-form';
import { SimulationSetup } from './simulation-request';

// Abre el formulario y emite solo si se pide simular
export function openSimulationForm(
  dialog: MatDialog,
  instruments: Instrument[],
  previous?: SimulationSetup,
): Observable<SimulationSetup> {
  return dialog
    .open(SimulationForm, { data: { instruments, previous }, width: '720px', maxWidth: '94vw', maxHeight: '96vh' })
    .afterClosed()
    .pipe(filter((setup): setup is SimulationSetup => !!setup));
}
