import { Injectable, signal } from '@angular/core';
import { SimulationRequest } from '../../core/api/api.models';

// Simulación sin guardar: solo vive en memoria mientras se está viendo
@Injectable({ providedIn: 'root' })
export class SimulationDraft {
  readonly request = signal<SimulationRequest | undefined>(undefined);
}
