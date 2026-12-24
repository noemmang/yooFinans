import { HttpClient } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { Observable } from 'rxjs';
import { CreatePlanRequest, InvestmentPlan } from './api.models';

// Cliente HTTP de los planes periódicos de una cartera
@Injectable({ providedIn: 'root' })
export class PlansApi {
  private readonly http = inject(HttpClient);

  list(portfolioId: number): Observable<InvestmentPlan[]> {
    return this.http.get<InvestmentPlan[]>(`/api/portfolios/${portfolioId}/plans`);
  }

  create(portfolioId: number, request: CreatePlanRequest): Observable<InvestmentPlan> {
    return this.http.post<InvestmentPlan>(`/api/portfolios/${portfolioId}/plans`, request);
  }

  delete(portfolioId: number, planId: number): Observable<void> {
    return this.http.delete<void>(`/api/portfolios/${portfolioId}/plans/${planId}`);
  }
}
