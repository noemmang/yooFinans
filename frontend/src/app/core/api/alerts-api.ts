import { HttpClient } from '@angular/common/http';
import { Injectable, inject, signal } from '@angular/core';
import { Observable } from 'rxjs';
import { CreateAlertRequest, PriceAlert } from './api.models';

// Cliente HTTP de las alertas de precio; guarda además el número de avisos sin ver para la pestaña
@Injectable({ providedIn: 'root' })
export class AlertsApi {
  private readonly http = inject(HttpClient);
  private readonly unseenState = signal(0);
  readonly unseen = this.unseenState.asReadonly();

  list(): Observable<PriceAlert[]> {
    return this.http.get<PriceAlert[]>('/api/alerts');
  }

  create(request: CreateAlertRequest): Observable<PriceAlert> {
    return this.http.post<PriceAlert>('/api/alerts', request);
  }

  delete(id: number): Observable<void> {
    return this.http.delete<void>(`/api/alerts/${id}`);
  }

  // Vuelve a pedir el número de avisos; si falla se deja el anterior, la insignia no merece un error en pantalla
  refreshUnseen(): void {
    this.http.get<{ count: number }>('/api/alerts/unseen-count').subscribe({
      next: ({ count }) => this.unseenState.set(count),
      error: () => undefined,
    });
  }

  // Marca los avisos como vistos y apaga la insignia
  markSeen(): void {
    this.http.post<void>('/api/alerts/seen', null).subscribe({
      next: () => this.unseenState.set(0),
      error: () => undefined,
    });
  }

  // Al cerrar sesión no debe quedar el número del usuario anterior
  clearUnseen(): void {
    this.unseenState.set(0);
  }
}
