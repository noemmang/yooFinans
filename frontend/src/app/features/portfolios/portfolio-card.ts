import { CurrencyPipe, DecimalPipe } from '@angular/common';
import { Component, computed, inject, input, output } from '@angular/core';
import { rxResource } from '@angular/core/rxjs-interop';
import { MatButtonModule } from '@angular/material/button';
import { RouterLink } from '@angular/router';
import { TranslocoDirective } from '@jsverse/transloco';
import { AnalyticsApi } from '../../core/api/analytics-api';
import { Portfolio } from '../../core/api/api.models';
import { LanguageService } from '../../core/i18n/language.service';

// Tarjeta de una cartera: valor actual, rentabilidad y reparto, tal como los calcula el backend
@Component({
  selector: 'app-portfolio-card',
  imports: [CurrencyPipe, DecimalPipe, MatButtonModule, RouterLink, TranslocoDirective],
  templateUrl: './portfolio-card.html',
  styleUrls: ['../../shared/card-grid.scss', './portfolio-card.scss'],
})
export class PortfolioCard {
  private readonly api = inject(AnalyticsApi);
  protected readonly language = inject(LanguageService);

  readonly portfolio = input.required<Portfolio>();
  readonly remove = output<void>();

  protected readonly summary = rxResource({
    params: () => this.portfolio().id,
    stream: ({ params }) => this.api.summary(params),
  });

  // Las posiciones de más peso primero, cada una con su color
  protected readonly positions = computed(() =>
    this.summary.hasValue()
      ? [...this.summary.value().positions]
          .sort((a, b) => b.weightPercent - a.weightPercent)
          .map((p, index) => ({ ...p, color: `var(--app-series-${(index % 6) + 1})` }))
      : [],
  );
}
