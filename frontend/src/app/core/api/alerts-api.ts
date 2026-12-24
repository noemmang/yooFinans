import { HttpClient } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { Observable } from 'rxjs';
import { CreateAlertRequest, PriceAlert } from './api.models';

// Cliente HTTP de las alertas de precio
@Injectable({ providedIn: 'root' })
export class AlertsApi {
  private readonly http = inject(HttpClient);

  list(): Observable<PriceAlert[]> {
    return this.http.get<PriceAlert[]>('/api/alerts');
  }

  create(request: CreateAlertRequest): Observable<PriceAlert> {
    return this.http.post<PriceAlert>('/api/alerts', request);
  }

  delete(id: number): Observable<void> {
    return this.http.delete<void>(`/api/alerts/${id}`);
  }
}
