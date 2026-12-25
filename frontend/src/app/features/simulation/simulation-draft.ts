import { Injectable, signal } from '@angular/core';
import { SimulationSetup } from './simulation-request';

// Simulación sin guardar: solo vive en memoria mientras se está viendo
@Injectable({ providedIn: 'root' })
export class SimulationDraft {
  readonly setup = signal<SimulationSetup | undefined>(undefined);
}
