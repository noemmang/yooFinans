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

  // Opciones del gráfico de líneas: fechas en X, cierre en Y sin forzar el cero y zoom por rango; los colores salen de los tokens del tema
  protected readonly chartOptions = computed<EChartsCoreOption>(() => {
    const prices = this.prices.value() ?? [];
    const primary = themeColor('--mat-sys-primary');
    const text = themeColor('--mat-sys-on-surface-variant');
    const line = themeColor('--mat-sys-outline-variant');
    return {
      color: [primary],
      textStyle: { color: text },
      grid: { left: 56, right: 24, top: 24, bottom: 72 },
      tooltip: {
        trigger: 'axis',
        backgroundColor: themeColor('--mat-sys-surface-container-high'),
        borderColor: line,
        textStyle: { color: themeColor('--mat-sys-on-surface') },
      },
      xAxis: { type: 'category', data: prices.map((p) => p.date), axisLine: { lineStyle: { color: line } } },
      yAxis: { type: 'value', scale: true, splitLine: { lineStyle: { color: line } } },
      dataZoom: [
        { type: 'inside' },
        {
          type: 'slider',
          borderColor: line,
          backgroundColor: 'transparent',
          fillerColor: withAlpha(primary, 0.2),
          dataBackground: { lineStyle: { color: line }, areaStyle: { color: withAlpha(line, 0.5) } },
          handleStyle: { color: primary, borderColor: primary },
          textStyle: { color: text },
        },
      ],
      series: [{ type: 'line', showSymbol: false, data: prices.map((p) => p.closePrice) }],
    };
  });
}

// Lee un token de color del tema (ECharts dibuja en canvas y no entiende var(--...))
function themeColor(token: string): string {
  return getComputedStyle(document.documentElement).getPropertyValue(token).trim();
}

// Convierte un color #rrggbb en rgba con la transparencia indicada
function withAlpha(hex: string, alpha: number): string {
  const value = parseInt(hex.slice(1), 16);
  return `rgba(${(value >> 16) & 255}, ${(value >> 8) & 255}, ${value & 255}, ${alpha})`;
}