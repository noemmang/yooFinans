import { formatCurrency, formatNumber } from '@angular/common';
import { Component, computed, inject, input, output } from '@angular/core';
import { rxResource } from '@angular/core/rxjs-interop';
import { TranslocoDirective } from '@jsverse/transloco';
import { forkJoin } from 'rxjs';
import { Instrument, SavedSimulation, SimulationResult } from '../../core/api/api.models';
import { SimulationsApi } from '../../core/api/simulations-api';
import { LanguageService } from '../../core/i18n/language.service';
import { CardFigures, SummaryCard } from '../../shared/summary-card/summary-card';
import { toRequests, toSetup } from './simulation-request';

// Calcula una simulación guardada y la pinta en la tarjeta común: cifras del reparto A y, si hay B, su resultado debajo
@Component({
  selector: 'app-simulation-card',
  imports: [SummaryCard, TranslocoDirective],
  template: `
    <app-summary-card
      *transloco="let t"
      [name]="simulation().name"
      [link]="['/simulation', simulation().id]"
      [removeLabel]="t('simulation.delete.label', { name: simulation().name })"
      [label]="
        t('simulation.cardValue', {
          amount: money(simulation().amount),
          frequency: t('simulation.' + simulation().frequency),
        })
      "
      [figures]="figures()"
      [failed]="!!results.error()"
      [extra]="second() ? t('simulation.cardB', second()!) : ''"
      [slices]="slices()"
      (remove)="remove.emit()"
    />
  `,
})
export class SimulationCard {
  private readonly api = inject(SimulationsApi);
  private readonly language = inject(LanguageService);

  readonly simulation = input.required<SavedSimulation>();
  readonly instruments = input.required<Instrument[]>();
  readonly remove = output<void>();

  protected readonly results = rxResource({
    params: () => this.simulation(),
    stream: ({ params }) => forkJoin(toRequests(toSetup(params)).map((request) => this.api.periodic(request))),
  });

  private readonly values = computed<SimulationResult[]>(() => (this.results.hasValue() ? this.results.value() : []));

  protected readonly figures = computed<CardFigures | null>(() => {
    const a = this.values()[0];
    return a ? { value: a.value, gain: a.gain, returnPercent: a.returnPercent, hasGain: true } : null;
  });

  protected readonly second = computed(() => {
    const b = this.values()[1];
    return b
      ? {
          value: this.money(b.value),
          percent: formatNumber(b.returnPercent, this.language.current(), '1.2-2'),
        }
      : null;
  });

  protected readonly slices = computed(() => {
    const names = new Map(this.instruments().map((i) => [i.id, i.name]));
    return this.simulation()
      .weights.filter((w) => w.a)
      .map((w) => ({ id: w.instrumentId, name: names.get(w.instrumentId) ?? '', percent: w.a! }));
  });

  protected money(value: number): string {
    return formatCurrency(value, this.language.current(), '€', 'EUR', '1.2-2');
  }
}
