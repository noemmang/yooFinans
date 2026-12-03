import { HttpClient, HttpParams } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { Observable } from 'rxjs';
import { Instrument, Price } from './api.models';

// Cliente HTTP escrito a mano de los endpoints de instrumentos y precios
@Injectable({ providedIn: 'root' })
export class InstrumentsApi {
  private readonly http = inject(HttpClient);

  // Devuelve el catálogo de instrumentos
  list(): Observable<Instrument[]> {
    return this.http.get<Instrument[]>('/api/instruments');
  }

  // Devuelve los cierres de un instrumento ordenados por fecha; from y to son fechas ISO (yyyy-MM-dd) opcionales
  prices(instrumentId: number, from?: string, to?: string): Observable<Price[]> {
    let params = new HttpParams();
    if (from) {
      params = params.set('from', from);
    }
    if (to) {
      params = params.set('to', to);
    }
    return this.http.get<Price[]>(`/api/instruments/${instrumentId}/prices`, { params });
  }
}
