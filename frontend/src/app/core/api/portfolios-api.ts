import { HttpClient } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { Observable } from 'rxjs';
import { CreatePortfolioRequest, Fees, Portfolio } from './api.models';

// Cliente HTTP escrito a mano de los endpoints de carteras (el token lo añade el interceptor)
@Injectable({ providedIn: 'root' })
export class PortfoliosApi {
  private readonly http = inject(HttpClient);

  // Devuelve las carteras del usuario autenticado
  list(): Observable<Portfolio[]> {
    return this.http.get<Portfolio[]>('/api/portfolios');
  }

  // Crea una cartera y devuelve la creada
  create(request: CreatePortfolioRequest): Observable<Portfolio> {
    return this.http.post<Portfolio>('/api/portfolios', request);
  }

  // Devuelve una cartera del usuario
  get(id: number): Observable<Portfolio> {
    return this.http.get<Portfolio>(`/api/portfolios/${id}`);
  }

  // Borra la cartera y todo su historial
  delete(id: number): Observable<void> {
    return this.http.delete<void>(`/api/portfolios/${id}`);
  }

  // Cambia el nombre y devuelve la cartera actualizada
  rename(id: number, name: string): Observable<Portfolio> {
    return this.http.put<Portfolio>(`/api/portfolios/${id}/name`, { name });
  }

  // Sustituye las comisiones y devuelve la cartera actualizada
  updateFees(id: number, fees: Fees): Observable<Portfolio> {
    return this.http.put<Portfolio>(`/api/portfolios/${id}/fees`, fees);
  }
}
