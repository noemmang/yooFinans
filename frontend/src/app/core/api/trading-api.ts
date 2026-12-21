import { HttpClient } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { Observable } from 'rxjs';
import { BuyRequest, Holding, SellRequest, Transaction } from './api.models';

// Cliente HTTP de compras, ventas, historial y posiciones de una cartera
@Injectable({ providedIn: 'root' })
export class TradingApi {
  private readonly http = inject(HttpClient);

  // Compra por importe y devuelve la operación ejecutada
  buy(portfolioId: number, request: BuyRequest): Observable<Transaction> {
    return this.http.post<Transaction>(`/api/portfolios/${portfolioId}/transactions/buy`, request);
  }

  // Venta por participaciones y devuelve la operación ejecutada
  sell(portfolioId: number, request: SellRequest): Observable<Transaction> {
    return this.http.post<Transaction>(`/api/portfolios/${portfolioId}/transactions/sell`, request);
  }

  // Historial, de la operación más reciente a la más antigua
  transactions(portfolioId: number): Observable<Transaction[]> {
    return this.http.get<Transaction[]>(`/api/portfolios/${portfolioId}/transactions`);
  }

  // Posiciones actuales
  holdings(portfolioId: number): Observable<Holding[]> {
    return this.http.get<Holding[]>(`/api/portfolios/${portfolioId}/holdings`);
  }
}
