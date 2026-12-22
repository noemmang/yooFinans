import { HttpClient } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { Observable } from 'rxjs';
import { PortfolioEvolution, PortfolioSummary } from './api.models';

// Cliente HTTP del resumen y la evolución de una cartera
@Injectable({ providedIn: 'root' })
export class AnalyticsApi {
  private readonly http = inject(HttpClient);

  summary(portfolioId: number): Observable<PortfolioSummary> {
    return this.http.get<PortfolioSummary>(`/api/portfolios/${portfolioId}/summary`);
  }

  evolution(portfolioId: number): Observable<PortfolioEvolution> {
    return this.http.get<PortfolioEvolution>(`/api/portfolios/${portfolioId}/evolution`);
  }
}
