import { Component, computed, input, output } from '@angular/core';
import { TranslocoDirective } from '@jsverse/transloco';
import { SavedSimulation } from '../../core/api/api.models';
import { CardFigures, SummaryCard } from '../../shared/summary-card/summary-card';
import { duration } from './simulation-format';

// Simulación guardada en la tarjeta común: su cifra principal y la ganancia o el plazo
@Component({
  selector: 'app-simulation-card',
  imports: [SummaryCard, TranslocoDirective],
  template: `
    <app-summary-card
      *transloco="let t"
      [name]="simulation().name"
      [link]="['/simulation', simulation().id]"
      [removeLabel]="t('simulation.delete.label', { name: simulation().name })"
      [renameLabel]="t('simulation.rename.label', { name: simulation().name })"
      [label]="t('simulation.card.' + simulation().type)"
      [figures]="figures()"
      [note]="months() === null ? t('simulation.type.' + simulation().type) : t('simulation.in', { time: time(months()!, t) })"
      (remove)="remove.emit()"
      (rename)="rename.emit()"
    />
  `,
})
export class SimulationCard {
  protected readonly time = duration;

  readonly simulation = input.required<SavedSimulation>();
  readonly remove = output<void>();
  readonly rename = output<void>();

  protected readonly months = computed(() => this.simulation().result.headline.months);

  protected readonly figures = computed<CardFigures>(() => {
    const { value, gain, returnPercent } = this.simulation().result.headline;
    return { value, gain: gain ?? 0, returnPercent: returnPercent ?? 0, hasGain: gain !== null };
  });
}
