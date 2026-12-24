import { CurrencyPipe, DatePipe, DecimalPipe } from '@angular/common';
import { Component, computed, inject, input } from '@angular/core';
import { MatCardModule } from '@angular/material/card';
import { TranslocoDirective } from '@jsverse/transloco';
import type { EChartsCoreOption } from 'echarts/core';
import { NgxEchartsDirective } from 'ngx-echarts';
import { PortfolioEvolution, PortfolioSummary } from '../../core/api/api.models';
import { LanguageService } from '../../core/i18n/language.service';
import { themeColor } from '../../core/theme/theme-color';

// Dashboard de una cartera: valor, ganancias, evolución y distribución, tal como los calcula el backend
@Component({
  selector: 'app-portfolio-dashboard',
  imports: [CurrencyPipe, DatePipe, DecimalPipe, MatCardModule, NgxEchartsDirective, TranslocoDirective],
  templateUrl: './portfolio-dashboard.html',
  styleUrl: './portfolio-dashboard.scss',
})
export class PortfolioDashboard {
  readonly summary = input.required<PortfolioSummary>();
  readonly evolution = input.required<PortfolioEvolution>();

  protected readonly language = inject(LanguageService);

  // Aviso si alguna posición se valora con un precio marcado como sospechoso
  protected readonly suspect = computed(() => this.summary().positions.some((p) => p.priceSuspect));

  // Valor por sesión (continua) y dinero aportado menos retirado (discontinua): la distancia entre ambas es la ganancia de importes del idioma activo
  protected readonly chartOptions = computed<EChartsCoreOption>(() => {
    const { points, currency } = this.evolution();
    const money = new Intl.NumberFormat(this.language.current(), { style: 'currency', currency });
    const number = new Intl.NumberFormat(this.language.current());
    const day = new Intl.DateTimeFormat(this.language.current(), { day: 'numeric', month: 'short', timeZone: 'UTC' });
    const line = themeColor('--mat-sys-outline-variant');
    const text = themeColor('--mat-sys-on-surface-variant');
    return {
      color: [themeColor('--mat-sys-primary'), themeColor('--mat-sys-on-surface-variant')],
      textStyle: { color: text },
      grid: { left: 8, right: 16, top: 16, bottom: 8, containLabel: true },
      tooltip: {
        trigger: 'axis',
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
        { type: 'line', showSymbol: points.length < 2, data: points.map((p) => p.marketValue) },
        {
          type: 'line',
          showSymbol: points.length < 2,
          lineStyle: { type: 'dashed' },
          // Redondeo a céntimos para que la resta no muestre decimales sueltos
          data: points.map((p) => Math.round((p.invested - p.withdrawn) * 100) / 100),
        },
      ],
    };
  });
}
