import { HttpClient } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { Observable } from 'rxjs';
import { BuyRequest, FundOrder, Holding, SellRequest, Transaction, TransactionPage, TransactionQuery, TransferRequest } from './api.models';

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

  // Traspaso con fecha entre fondos: devuelve la salida y la entrada
  transfer(portfolioId: number, request: TransferRequest): Observable<Transaction[]> {
    return this.http.post<Transaction[]>(`/api/portfolios/${portfolioId}/transactions/transfer`, request);
  }

  // Traspaso sin fecha: queda como orden pendiente
  transferOrder(portfolioId: number, request: TransferRequest): Observable<FundOrder> {
    return this.http.post<FundOrder>(`/api/portfolios/${portfolioId}/orders/transfer`, request);
  }

  // Página del historial, de la operación más reciente a la más antigua, con los filtros indicados
  transactions(portfolioId: number, query: TransactionQuery): Observable<TransactionPage> {
    const params: Record<string, string | number> = { page: query.page };
    if (query.type) params['type'] = query.type;
    if (query.instrumentId) params['instrumentId'] = query.instrumentId;
    return this.http.get<TransactionPage>(`/api/portfolios/${portfolioId}/transactions`, { params });
  }

  // Posiciones actuales
  holdings(portfolioId: number): Observable<Holding[]> {
    return this.http.get<Holding[]>(`/api/portfolios/${portfolioId}/holdings`);
  }

  // Órdenes de fondos: la compra y la venta sin fecha quedan pendientes
  buyOrder(portfolioId: number, request: BuyRequest): Observable<FundOrder> {
    return this.http.post<FundOrder>(`/api/portfolios/${portfolioId}/orders/buy`, request);
  }

  sellOrder(portfolioId: number, request: SellRequest): Observable<FundOrder> {
    return this.http.post<FundOrder>(`/api/portfolios/${portfolioId}/orders/sell`, request);
  }

  orders(portfolioId: number): Observable<FundOrder[]> {
    return this.http.get<FundOrder[]>(`/api/portfolios/${portfolioId}/orders`);
  }

  removeOrder(portfolioId: number, orderId: number): Observable<void> {
    return this.http.delete<void>(`/api/portfolios/${portfolioId}/orders/${orderId}`);
  }
}
