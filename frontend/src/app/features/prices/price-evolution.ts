import { DatePipe, DecimalPipe } from '@angular/common';
import { HttpErrorResponse } from '@angular/common/http';
import { Component, computed, inject, linkedSignal } from '@angular/core';
import { rxResource } from '@angular/core/rxjs-interop';
import { MatCardModule } from '@angular/material/card';
import { MatFormFieldModule } from '@angular/material/form-field';
import { MatProgressBarModule } from '@angular/material/progress-bar';
import { MatSelectModule } from '@angular/material/select';
import { TranslocoDirective } from '@jsverse/transloco';
import type { EChartsCoreOption } from 'echarts/core';
import { NgxEchartsDirective } from 'ngx-echarts';
import { ApiError } from '../../core/api/api.models';
import { InstrumentsApi } from '../../core/api/instruments-api';

// Pantalla de evolución de precios: elige un instrumento y dibuja sus cierres diarios
@Component({
  selector: 'app-price-evolution',
  imports: [
    DatePipe,
    DecimalPipe,
    MatCardModule,
    MatFormFieldModule,
    MatProgressBarModule,
    MatSelectModule,
    NgxEchartsDirective,
    TranslocoDirective,
  ],
  templateUrl: './price-evolution.html',
  styleUrl: './price-evolution.scss',
})
export class PriceEvolution {
  private readonly api = inject(InstrumentsApi);

  protected readonly instruments = rxResource({ stream: () => this.api.list() });

  // Instrumento elegido: por defecto el primero del catálogo; el usuario puede cambiarlo
  protected readonly selectedId = linkedSignal<number | null>(() => this.instruments.value()?.[0]?.id ?? null);

  protected readonly prices = rxResource({
    params: () => this.selectedId() ?? undefined,
    stream: ({ params }) => this.api.prices(params),
  });

  // Último cierre almacenado, si hay alguno
  protected readonly last = computed(() => this.prices.value()?.at(-1));

  protected readonly loading = computed(() => this.instruments.isLoading() || this.prices.isLoading());

  // Código de error de la API (o UNKNOWN si no hay cuerpo); el texto lo pone Transloco
  protected readonly errorCode = computed(() => {
    const error = this.instruments.error() ?? this.prices.error();
    if (!error) {
      return null;
    }
    const cause = (error as { cause?: unknown }).cause ?? error;
    return (cause instanceof HttpErrorResponse ? (cause.error as ApiError | null)?.code : undefined) ?? 'UNKNOWN';
  });

  // Opciones del gráfico de líneas: fechas en X, cierre en Y sin forzar el cero y zoom por rango
  protected readonly chartOptions = computed<EChartsCoreOption>(() => {
    const prices = this.prices.value() ?? [];
    return {
      grid: { left: 56, right: 24, top: 24, bottom: 72 },
      tooltip: { trigger: 'axis' },
      xAxis: { type: 'category', data: prices.map((p) => p.date) },
      yAxis: { type: 'value', scale: true },
      dataZoom: [{ type: 'inside' }, { type: 'slider' }],
      series: [{ type: 'line', showSymbol: false, data: prices.map((p) => p.closePrice) }],
    };
  });
}
