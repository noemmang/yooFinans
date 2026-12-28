import { HttpClient } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { Observable } from 'rxjs';
import { InstrumentEvolution, PortfolioEvolution, PortfolioSummary, TaxReport } from './api.models';

// Cliente HTTP del análisis y la estimación fiscal de una cartera
@Injectable({ providedIn: 'root' })
export class AnalyticsApi {
  private readonly http = inject(HttpClient);

  summary(portfolioId: number): Observable<PortfolioSummary> {
    return this.http.get<PortfolioSummary>(`/api/portfolios/${portfolioId}/summary`);
  }

  evolution(portfolioId: number): Observable<PortfolioEvolution> {
    return this.http.get<PortfolioEvolution>(`/api/portfolios/${portfolioId}/evolution`);
  }

  instrumentEvolution(portfolioId: number): Observable<InstrumentEvolution[]> {
    return this.http.get<InstrumentEvolution[]>(`/api/portfolios/${portfolioId}/evolution/instruments`);
  }

  tax(portfolioId: number): Observable<TaxReport> {
    return this.http.get<TaxReport>(`/api/portfolios/${portfolioId}/tax`);
  }
}
