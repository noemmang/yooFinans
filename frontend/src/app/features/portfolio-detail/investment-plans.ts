import { CurrencyPipe, DatePipe } from '@angular/common';
import { Component, TemplateRef, computed, inject, input, output, signal } from '@angular/core';
import { rxResource } from '@angular/core/rxjs-interop';
import { MatButtonModule } from '@angular/material/button';
import { MatCardModule } from '@angular/material/card';
import { MatDialog, MatDialogModule } from '@angular/material/dialog';
import { TranslocoDirective } from '@jsverse/transloco';
import { errorCodeOf } from '../../core/api/api-error';
import { Instrument } from '../../core/api/api.models';
import { PlansApi } from '../../core/api/plans-api';
import { LanguageService } from '../../core/i18n/language.service';
import { PlanForm } from './plan-form';

// Planes periódicos de una cartera: lista, alta en ventana emergente y borrado con confirmación
@Component({
  selector: 'app-investment-plans',
  imports: [CurrencyPipe, DatePipe, MatButtonModule, MatCardModule, MatDialogModule, PlanForm, TranslocoDirective],
  templateUrl: './investment-plans.html',
  styleUrl: './investment-plans.scss',
})
export class InvestmentPlans {
  private readonly api = inject(PlansApi);
  private readonly dialog = inject(MatDialog);
  protected readonly language = inject(LanguageService);

  readonly portfolioId = input.required<number>();
  readonly currency = input.required<string>();
  readonly instruments = input.required<Instrument[]>();
  // Un plan nuevo puede haber comprado ya: la pantalla tiene que recargar sus cifras
  readonly changed = output<void>();

  protected readonly plans = rxResource({
    params: () => this.portfolioId(),
    stream: ({ params }) => this.api.list(params),
  });
  protected readonly confirming = signal<number | null>(null);
  private readonly deleteError = signal<string | null>(null);

  protected readonly errorCode = computed(() => {
    const error = this.plans.error();
    return error ? errorCodeOf(error) : this.deleteError();
  });

  protected readonly tickers = computed(() => new Map(this.instruments().map((i) => [i.id, i.ticker])));

  protected open(content: TemplateRef<unknown>): void {
    this.dialog.open(content, { width: '720px', maxWidth: '94vw', maxHeight: '96vh' });
  }

  protected onCreated(): void {
    this.plans.reload();
    this.changed.emit();
  }

  protected delete(planId: number): void {
    this.confirming.set(null);
    this.deleteError.set(null);
    this.api.delete(this.portfolioId(), planId).subscribe({
      next: () => this.plans.reload(),
      error: (error: unknown) => this.deleteError.set(errorCodeOf(error)),
    });
  }
}
