import { Component, computed, inject, input, output } from '@angular/core';
import { rxResource } from '@angular/core/rxjs-interop';
import { TranslocoDirective } from '@jsverse/transloco';
import { AnalyticsApi } from '../../core/api/analytics-api';
import { Portfolio } from '../../core/api/api.models';
import { CardFigures, SummaryCard } from '../../shared/summary-card/summary-card';

// Pide el resumen de una cartera y lo pinta en la tarjeta común
@Component({
  selector: 'app-portfolio-card',
  imports: [SummaryCard, TranslocoDirective],
  template: `
    <app-summary-card
      *transloco="let t"
      [name]="portfolio().name"
      [link]="['/portfolios', portfolio().id]"
      [removeLabel]="t('portfolios.delete.label', { name: portfolio().name })"
      [renameLabel]="t('portfolios.rename.label', { name: portfolio().name })"
      [label]="t('dashboard.value')"
      [figures]="figures()"
      [failed]="!!summary.error()"
      [slices]="slices()"
      (remove)="remove.emit()"
      (rename)="rename.emit()"
    />
  `,
})
export class PortfolioCard {
  private readonly api = inject(AnalyticsApi);

  readonly portfolio = input.required<Portfolio>();
  readonly remove = output<void>();
  readonly rename = output<void>();

  protected readonly summary = rxResource({
    params: () => this.portfolio().id,
    stream: ({ params }) => this.api.summary(params),
  });

  protected readonly figures = computed<CardFigures | null>(() => {
    if (!this.summary.hasValue()) {
      return null;
    }
    const s = this.summary.value();
    return { value: s.marketValue, gain: s.totalGain, returnPercent: s.returnPercent, hasGain: !!s.invested };
  });

  protected readonly slices = computed(() =>
    this.summary.hasValue()
      ? this.summary.value().positions.map((p) => ({ id: p.instrumentId, name: p.name, percent: p.weightPercent }))
      : [],
  );
}
