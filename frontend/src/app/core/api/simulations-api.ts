import { HttpClient } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { Observable } from 'rxjs';
import { SavedSimulation, SimulationRequest, SimulationResult } from './api.models';

// Cliente HTTP de las simulaciones a futuro
@Injectable({ providedIn: 'root' })
export class SimulationsApi {
  private readonly http = inject(HttpClient);

  // Calcula sin guardar nada
  calculate(request: SimulationRequest): Observable<SimulationResult> {
    return this.http.post<SimulationResult>('/api/simulations/calculate', request);
  }

  saved(): Observable<SavedSimulation[]> {
    return this.http.get<SavedSimulation[]>('/api/simulations');
  }

  save(name: string, simulation: SimulationRequest): Observable<SavedSimulation> {
    return this.http.post<SavedSimulation>('/api/simulations', { name, simulation });
  }

  // Cambia el nombre de una guardada
  rename(id: number, name: string): Observable<SavedSimulation> {
    return this.http.put<SavedSimulation>(`/api/simulations/${id}/name`, { name });
  }

  delete(id: number): Observable<void> {
    return this.http.delete<void>(`/api/simulations/${id}`);
  }
}
