import { HttpClient } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { Observable } from 'rxjs';
import { SimulationRequest, SimulationResult } from './api.models';

// Cliente HTTP de la simulación histórica de aportaciones periódicas
@Injectable({ providedIn: 'root' })
export class SimulationsApi {
  private readonly http = inject(HttpClient);

  // Simula un reparto; no guarda nada en el backend
  periodic(request: SimulationRequest): Observable<SimulationResult> {
    return this.http.post<SimulationResult>('/api/simulations/periodic', request);
  }
}
