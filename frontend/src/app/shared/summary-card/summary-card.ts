import { CurrencyPipe, DecimalPipe } from '@angular/common';
import { Component, computed, inject, input, output } from '@angular/core';
import { MatButtonModule } from '@angular/material/button';
import { RouterLink } from '@angular/router';
import { TranslocoDirective } from '@jsverse/transloco';
import { LanguageService } from '../../core/i18n/language.service';
import { Icon } from '../icon/icon';

export interface CardFigures {
  value: number;
  gain: number;
  returnPercent: number;
  // false mientras no haya nada con lo que calcular una ganancia
  hasGain: boolean;
}

export interface CardSlice {
  id: number;
  name: string;
  percent: number;
}

// Tarjeta única de carteras y simulaciones: nombre, valor, ganancia y reparto; abre su detalle al pulsarla
@Component({
  selector: 'app-summary-card',
  imports: [CurrencyPipe, DecimalPipe, Icon, MatButtonModule, RouterLink, TranslocoDirective],
  templateUrl: './summary-card.html',
  styleUrl: './summary-card.scss',
})
export class SummaryCard {
  protected readonly language = inject(LanguageService);

  readonly name = input.required<string>();
  readonly link = input.required<(string | number)[]>();
  readonly removeLabel = input.required<string>();
  // Con texto aparece además el botón de renombrar
  readonly renameLabel = input('');
  readonly label = input.required<string>();
  // Sin cifras se muestra «calculando», o el error si lo hay
  readonly figures = input<CardFigures | null>(null);
  readonly failed = input(false);
  readonly extra = input('');
  // Sustituye al aviso de «sin operaciones» cuando no hay ganancia que enseñar
  readonly note = input('');
  readonly slices = input<CardSlice[]>([]);
  readonly remove = output<void>();
  readonly rename = output<void>();

  // De más a menos peso, cada tramo con su color
  protected readonly mix = computed(() =>
    [...this.slices()]
      .sort((a, b) => b.percent - a.percent)
      .map((slice, index) => ({ ...slice, color: `var(--app-series-${(index % 6) + 1})` })),
  );
}
