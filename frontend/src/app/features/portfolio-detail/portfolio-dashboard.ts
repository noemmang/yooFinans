import { CurrencyPipe, DatePipe, DecimalPipe } from '@angular/common';
import { Component, computed, inject, input, signal } from '@angular/core';
import { toSignal } from '@angular/core/rxjs-interop';
import { MatButtonToggleModule } from '@angular/material/button-toggle';
import { MatCardModule } from '@angular/material/card';
import { TranslocoDirective, TranslocoService } from '@jsverse/transloco';
import type { EChartsCoreOption } from 'echarts/core';
import { NgxEchartsDirective } from 'ngx-echarts';
import { PortfolioEvolution, PortfolioSummary } from '../../core/api/api.models';
import { LanguageService } from '../../core/i18n/language.service';
import { Viewport } from '../../core/layout/viewport';
import { themeColor } from '../../core/theme/theme-color';
import { InstrumentEvolutionChart } from './instrument-evolution';
import { CloseTooltipOutside } from '../../shared/chart-tooltip/close-tooltip-outside';

type Section = 'evolution' | 'distribution' | 'returns';

// Dashboard de una cartera: valor, ganancias, evolución y distribución, tal como los calcula el backend
@Component({
  selector: 'app-portfolio-dashboard',
  imports: [
    CurrencyPipe,
    DatePipe,
    DecimalPipe,
    InstrumentEvolutionChart,
    MatButtonToggleModule,
    MatCardModule,
    CloseTooltipOutside,
    NgxEchartsDirective,
    TranslocoDirective,
  ],
  templateUrl: './portfolio-dashboard.html',
  styleUrl: './portfolio-dashboard.scss',
})
export class PortfolioDashboard {
  readonly summary = input.required<PortfolioSummary>();
  readonly evolution = input.required<PortfolioEvolution>();

  // Sin id no se ofrece la vista por instrumento, que pide sus datos aparte
  readonly portfolioId = input<number>();

  protected readonly language = inject(LanguageService);
  private readonly transloco = inject(TranslocoService);
  // Vuelve a pintar los nombres de las líneas al cambiar de idioma
  private readonly translations = toSignal(this.transloco.selectTranslation());
  protected readonly view = signal<'total' | 'instruments'>('total');

  // En móvil se ve una sección cada vez; en escritorio todas
  protected readonly viewport = inject(Viewport);
  protected readonly section = signal<Section>('evolution');

  protected hidden(section: Section): boolean {
    return this.viewport.mobile() && this.section() !== section;
  }

  // Aviso si alguna posición se valora con un precio marcado como sospechoso
  protected readonly suspect = computed(() => this.summary().positions.some((p) => p.priceSuspect));

  // Qué compara el gráfico circular: valor actual o coste de lo que sigue en cartera
  protected readonly metric = signal<'value' | 'cost'>('value');

  // Sectores del círculo a partir de los pesos que calcula el backend
  protected readonly donut = computed(() => {
    const byValue = this.metric() === 'value';
    let start = 0;
    const slices = this.summary().positions.map((p, index) => {
      const from = start;
      start += byValue ? p.weightPercent : p.costWeightPercent;
      return `${this.color(index)} ${from}% ${start}%`;
    });
    return `conic-gradient(${slices.join(', ')})`;
  });

  // Reparto entre lo aportado y la ganancia (o la pérdida sobre lo aportado); el porcentaje llega del backend
  protected readonly split = computed(() => {
    const gain = this.summary().gainSharePercent;
    const share = Math.min(Math.abs(gain), 100);
    const rest = 100 - share;
    const color = gain < 0 ? 'var(--app-loss)' : 'var(--app-gain)';
    return {
      loss: gain < 0,
      share,
      rest,
      gradient: `conic-gradient(var(--app-series-1) 0 ${rest}%, ${color} ${rest}% 100%)`,
    };
  });

  // Color de cada posición; se repiten si hay más posiciones que colores
  protected color(index: number): string {
    return `var(--app-series-${(index % 6) + 1})`;
  }

  // Longitud de la barra respecto a la mayor rentabilidad, en positivo o negativo
  protected barWidth(returnPercent: number): number {
    const max = Math.max(...this.summary().positions.map((p) => Math.abs(p.returnPercent)));
    return max ? (Math.abs(returnPercent) / max) * 100 : 0;
  }

  // Valor por sesión (continua) y dinero aportado menos retirado (discontinua)
  protected readonly chartOptions = computed<EChartsCoreOption>(() => {
    this.translations();
    const { points, currency } = this.evolution();
    const money = new Intl.NumberFormat(this.language.current(), { style: 'currency', currency });
    const number = new Intl.NumberFormat(this.language.current());
    const day = new Intl.DateTimeFormat(this.language.current(), { day: 'numeric', month: 'short', timeZone: 'UTC' });
    const line = themeColor('--mat-sys-outline-variant');
    const text = themeColor('--mat-sys-on-surface-variant');
    return {
      color: [themeColor('--mat-sys-primary'), themeColor('--mat-sys-on-surface-variant')],
      textStyle: { color: text },
      grid: { left: 0, right: 8, top: 12, bottom: 0, containLabel: true },
      tooltip: {
        trigger: 'axis',
        confine: true,
        valueFormatter: (value: number) => money.format(value),
        backgroundColor: themeColor('--mat-sys-surface-container-high'),
        borderColor: line,
        textStyle: { color: themeColor('--mat-sys-on-surface') },
      },
      xAxis: {
        type: 'category',
        data: points.map((p) => p.date),
        axisLine: { lineStyle: { color: line } },
        axisLabel: { color: text, formatter: (date: string) => day.format(new Date(date)) },
      },
      yAxis: {
        type: 'value',
        scale: true,
        splitLine: { lineStyle: { color: line } },
        axisLabel: { color: text, formatter: (value: number) => number.format(value) },
      },
      // Con una sola sesión no hay línea que dibujar: se muestra el punto
      series: [
        {
          type: 'line',
          name: this.transloco.translate('dashboard.value'),
          showSymbol: points.length < 2,
          data: points.map((p) => p.marketValue),
        },
        {
          type: 'line',
          name: this.transloco.translate('dashboard.netInvested'),
          showSymbol: points.length < 2,
          lineStyle: { type: 'dashed' },
          // Redondeo a céntimos para que la resta no muestre decimales sueltos
          data: points.map((p) => Math.round((p.invested - p.withdrawn) * 100) / 100),
        },
      ],
    };
  });
}
