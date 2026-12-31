import { HttpClient, HttpParams } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { Observable, shareReplay, tap } from 'rxjs';
import { Instrument, MarketInstrument, Price, PriceComparison } from './api.models';

// Los precios son de cierre diario: se reutiliza la respuesta unos minutos al moverse entre pantallas
const MARKET_CACHE_MS = 5 * 60_000;

// Cliente HTTP escrito a mano de los endpoints de instrumentos y precios
@Injectable({ providedIn: 'root' })
export class InstrumentsApi {
  private readonly http = inject(HttpClient);
  private marketCache: { at: number; data: Observable<MarketInstrument[]> } | null = null;

  // Devuelve el catálogo de instrumentos
  list(): Observable<Instrument[]> {
    return this.http.get<Instrument[]>('/api/instruments');
  }

  // Devuelve el catálogo con el último cierre y las variaciones de cada instrumento
  market(): Observable<MarketInstrument[]> {
    if (!this.marketCache || Date.now() - this.marketCache.at > MARKET_CACHE_MS) {
      const data = this.http.get<MarketInstrument[]>('/api/instruments/market').pipe(
        // Un fallo no se guarda: la siguiente pantalla vuelve a pedirlo
        tap({ error: () => (this.marketCache = null) }),
        shareReplay({ bufferSize: 1, refCount: false }),
      );
      this.marketCache = { at: Date.now(), data };
    }
    return this.marketCache.data;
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
