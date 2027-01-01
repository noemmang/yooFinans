import { CurrencyPipe, DatePipe, DecimalPipe } from '@angular/common';
import { Component, computed, inject, input } from '@angular/core';
import { toSignal } from '@angular/core/rxjs-interop';
import { MatCardModule } from '@angular/material/card';
import { TranslocoDirective, TranslocoService } from '@jsverse/transloco';
import type { EChartsCoreOption } from 'echarts/core';
import { NgxEchartsDirective } from 'ngx-echarts';
import { SimulationBlock, SimulationResult } from '../../core/api/api.models';
import { LanguageService } from '../../core/i18n/language.service';
import { themeColor } from '../../core/theme/theme-color';
import { duration } from './simulation-format';
import { CloseTooltipOutside } from '../../shared/chart-tooltip/close-tooltip-outside';

// Las líneas de referencia van discontinuas; el resto toma los colores de las series en orden
const REFERENCES: Record<string, string> = {
  contributed: '--mat-sys-on-surface-variant',
  target: '--mat-sys-on-surface',
};

// Pinta el resultado de cualquier tipo: una tarjeta por bloque con su tabla y su gráfico
@Component({
  selector: 'app-simulation-result',
  imports: [CurrencyPipe, DatePipe, DecimalPipe, MatCardModule, CloseTooltipOutside, NgxEchartsDirective, TranslocoDirective],
  templateUrl: './simulation-result.html',
  styleUrl: './simulation-result.scss',
})
export class SimulationResultView {
  private readonly transloco = inject(TranslocoService);
  protected readonly language = inject(LanguageService);
  protected readonly duration = duration;

  readonly result = input.required<SimulationResult>();

  // Se vuelven a pintar las etiquetas al cambiar de idioma
  private readonly translations = toSignal(this.transloco.selectTranslation());

  protected readonly blocks = computed(() => {
    this.translations();
    return this.result().blocks.map((block) => ({ ...block, chart: block.series.length ? this.chart(block) : null }));
  });

  private chart(block: SimulationBlock): EChartsCoreOption {
    const locale = this.language.current();
    const money = new Intl.NumberFormat(locale, { style: 'currency', currency: 'EUR' });
    const compact = new Intl.NumberFormat(locale, { notation: 'compact' });
    const line = themeColor('--mat-sys-outline-variant');
    const text = themeColor('--mat-sys-on-surface-variant');
    const length = Math.max(...block.series.map((s) => s.values.length));
    let color = 0;
    return {
      textStyle: { color: text },
      grid: { left: 0, right: 8, top: 40, bottom: 28, containLabel: true },
      legend: { type: 'scroll', top: 0, textStyle: { color: text } },
      tooltip: {
        trigger: 'axis',
        confine: true,
        valueFormatter: (value: number) => (value == null ? '-' : money.format(value)),
        backgroundColor: themeColor('--mat-sys-surface-container-high'),
        borderColor: line,
        textStyle: { color: themeColor('--mat-sys-on-surface') },
      },
      xAxis: {
        type: 'category',
        name: this.transloco.translate('simulation.axis.' + block.axis),
        nameLocation: 'middle',
        nameGap: 28,
        data: Array.from({ length }, (_, i) => String(block.start + i)),
        axisLine: { lineStyle: { color: line } },
        axisLabel: { color: text },
      },
      yAxis: {
        type: 'value',
        splitLine: { lineStyle: { color: line } },
        axisLabel: { color: text, formatter: (value: number) => compact.format(value) },
      },
      series: block.series.map((series) => {
        const reference = REFERENCES[series.key];
        return {
          name: this.transloco.translate('simulation.series.' + series.key),
          type: 'line',
          color: themeColor(reference ?? `--app-series-${(color++ % 6) + 1}`),
          lineStyle: { type: reference ? 'dashed' : 'solid' },
          showSymbol: false,
          data: series.values,
        };
      }),
    };
  }
}
