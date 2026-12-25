import { CurrencyPipe, DatePipe, DecimalPipe } from '@angular/common';
import { Component, computed, inject, input, signal } from '@angular/core';
import { rxResource } from '@angular/core/rxjs-interop';
import { MatButtonModule } from '@angular/material/button';
import { MatDialogModule, MatDialogRef } from '@angular/material/dialog';
import { MatFormFieldModule } from '@angular/material/form-field';
import { MatProgressBarModule } from '@angular/material/progress-bar';
import { MatSelectModule } from '@angular/material/select';
import { TranslocoDirective } from '@jsverse/transloco';
import { AnalyticsApi } from '../../core/api/analytics-api';
import { errorCodeOf } from '../../core/api/api-error';
import { LanguageService } from '../../core/i18n/language.service';

// Estimación fiscal de una cartera por ejercicio; todas las cifras llegan calculadas del backend
@Component({
  selector: 'app-tax-summary',
  imports: [
    CurrencyPipe,
    DatePipe,
    DecimalPipe,
    MatButtonModule,
    MatDialogModule,
    MatFormFieldModule,
    MatProgressBarModule,
    MatSelectModule,
    TranslocoDirective,
  ],
  templateUrl: './tax-summary.html',
  styleUrl: './tax-summary.scss',
})
export class TaxSummary {
  private readonly analyticsApi = inject(AnalyticsApi);
  // Solo existe dentro de una ventana emergente
  protected readonly dialogRef = inject(MatDialogRef, { optional: true });
  protected readonly language = inject(LanguageService);

  readonly portfolioId = input.required<number>();

  // Se pide al abrir la ventana, así siempre refleja las últimas operaciones
  protected readonly report = rxResource({
    params: () => this.portfolioId(),
    stream: ({ params }) => this.analyticsApi.tax(params),
  });

  protected readonly errorCode = computed(() => {
    const error = this.report.error();
    return error ? errorCodeOf(error) : null;
  });

  // Ejercicio elegido; null significa el más reciente
  protected readonly selected = signal<number | null>(null);
  protected readonly year = computed(() => {
    const years = this.report.hasValue() ? this.report.value().years : [];
    return years.find((y) => y.year === this.selected()) ?? years[0];
  });
}
