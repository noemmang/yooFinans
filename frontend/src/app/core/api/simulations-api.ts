import { HttpClient } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { Observable } from 'rxjs';
import { SaveSimulationRequest, SavedSimulation, SimulationRequest, SimulationResult } from './api.models';

// Cliente HTTP de la simulación histórica de aportaciones periódicas
@Injectable({ providedIn: 'root' })
export class SimulationsApi {
  private readonly http = inject(HttpClient);

  saved(): Observable<SavedSimulation[]> {
    return this.http.get<SavedSimulation[]>('/api/simulations/saved');
  }

  save(request: SaveSimulationRequest): Observable<SavedSimulation> {
    return this.http.post<SavedSimulation>('/api/simulations/saved', request);
  }

  delete(id: number): Observable<void> {
    return this.http.delete<void>(`/api/simulations/saved/${id}`);
  }

  // Simula un reparto; no guarda nada en el backend
  periodic(request: SimulationRequest): Observable<SimulationResult> {
    return this.http.post<SimulationResult>('/api/simulations/periodic', request);
  }
}
