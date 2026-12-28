import { HttpClient, HttpParams } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { Observable } from 'rxjs';
import { Instrument, MarketInstrument, Price, PriceComparison } from './api.models';

// Cliente HTTP escrito a mano de los endpoints de instrumentos y precios
@Injectable({ providedIn: 'root' })
export class InstrumentsApi {
  private readonly http = inject(HttpClient);

  // Devuelve el catálogo de instrumentos
  list(): Observable<Instrument[]> {
    return this.http.get<Instrument[]>('/api/instruments');
  }

  // Devuelve el catálogo con el último cierre y las variaciones de cada instrumento
  market(): Observable<MarketInstrument[]> {
    return this.http.get<MarketInstrument[]>('/api/instruments/market');
  }

  // Devuelve la variación en % de 2 o 3 instrumentos en su periodo común, calculada por el backend
  compare(ids: number[]): Observable<PriceComparison> {
    return this.http.get<PriceComparison>('/api/instruments/compare', { params: { ids: ids.join(',') } });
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
