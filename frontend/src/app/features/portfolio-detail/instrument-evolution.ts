import { CurrencyPipe, DecimalPipe } from '@angular/common';
import { Component, computed, inject, input } from '@angular/core';
import { rxResource } from '@angular/core/rxjs-interop';
import { TranslocoDirective } from '@jsverse/transloco';
import type { EChartsCoreOption } from 'echarts/core';
import { NgxEchartsDirective } from 'ngx-echarts';
import { errorCodeOf } from '../../core/api/api-error';
import { AnalyticsApi } from '../../core/api/analytics-api';
import { PortfolioSummary } from '../../core/api/api.models';
import { LanguageService } from '../../core/i18n/language.service';
import { themeColor } from '../../core/theme/theme-color';
import { Loading } from '../../shared/loading/loading';
import { CloseTooltipOutside } from '../../shared/chart-tooltip/close-tooltip-outside';

// Rentabilidad de cada instrumento de la cartera, una línea de color por instrumento
@Component({
  selector: 'app-instrument-evolution',
  imports: [CurrencyPipe, DecimalPipe, Loading, CloseTooltipOutside, NgxEchartsDirective, TranslocoDirective],
  template: `
    <ng-container *transloco="let t">
      @if (series.isLoading()) {
        <app-loading />
      }
      @if (errorCode(); as code) {
        <p role="alert">{{ t('errors.' + code) }}</p>
      } @else if (items().length) {
        <div echarts appCloseTooltipOutside class="chart" [options]="chartOptions()" [autoResize]="true"></div>
        <ul>
          @for (item of items(); track item.instrumentId) {
            <li>
              <span class="dot" [style.background]="'var(' + item.color + ')'"></span>
              <span class="name">{{ item.name }} <small>{{ item.ticker }}</small></span>
              @if (item.last; as last) {
                <span [class.gain]="last.gain > 0" [class.loss]="last.gain < 0">
                  {{ last.gain > 0 ? '+' : '' }}{{ last.gain | currency: summary().currency : 'symbol' : '1.2-2' : language.current() }}
                  ({{ last.returnPercent | number: '1.2-2' : language.current() }} %)
                </span>
              }
            </li>
          }
        </ul>
      }
    </ng-container>
  `,
  styles: `
    .chart { height: 280px; }
    ul { margin: 8px 0; padding: 0; list-style: none; }
    li { display: flex; flex-wrap: wrap; align-items: center; gap: 4px 8px; padding: 6px 0; }
    .dot { width: 10px; height: 10px; border-radius: 50%; }
    .name { flex: 1; min-width: 60%; }
    small { color: var(--mat-sys-on-surface-variant); font: var(--mat-sys-label-medium); }
    @media (max-width: 599.98px) { .chart { height: 240px; } }
    .gain { color: var(--app-gain); }
    .loss { color: var(--app-loss); }
  `,
})
export class InstrumentEvolutionChart {
  readonly portfolioId = input.required<number>();
  readonly summary = input.required<PortfolioSummary>();

  private readonly api = inject(AnalyticsApi);
  protected readonly language = inject(LanguageService);

  // Depende del resumen para volver a pedirse después de una operación
  protected readonly series = rxResource({
    params: () => ({ id: this.portfolioId(), summary: this.summary() }),
    stream: ({ params }) => this.api.instrumentEvolution(params.id),
  });

  protected readonly errorCode = computed(() => {
    const error = this.series.error();
    return error ? errorCodeOf(error) : null;
  });

  // Mismo color que en el círculo de distribución; los ya vendidos usan los siguientes
  protected readonly items = computed(() => {
    const positions = this.summary().positions.map((p) => p.instrumentId);
    let closed = positions.length;
    return (this.series.hasValue() ? this.series.value() : []).map((s) => {
      const open = positions.indexOf(s.instrumentId);
      const index = open >= 0 ? open : closed++;
      return { ...s, color: `--app-series-${(index % 6) + 1}`, last: s.points.at(-1) };
    });
  });

  protected readonly chartOptions = computed<EChartsCoreOption>(() => {
    const items = this.items();
    const lang = this.language.current();
    const number = new Intl.NumberFormat(lang, { minimumFractionDigits: 2, maximumFractionDigits: 2 });
    const day = new Intl.DateTimeFormat(lang, { day: 'numeric', month: 'short' });
    const line = themeColor('--mat-sys-outline-variant');
    return {
      color: items.map((item) => themeColor(item.color)),
      textStyle: { color: themeColor('--mat-sys-on-surface-variant') },
      grid: { left: 0, right: 8, top: 12, bottom: 0, containLabel: true },
      tooltip: {
        trigger: 'axis',
        confine: true,
        valueFormatter: (value: number) => `${number.format(value)} %`,
        backgroundColor: themeColor('--mat-sys-surface-container-high'),
        borderColor: line,
        textStyle: { color: themeColor('--mat-sys-on-surface') },
      },
      xAxis: {
        type: 'time',
        axisLine: { lineStyle: { color: line } },
        axisLabel: { hideOverlap: true, formatter: (value: number) => day.format(value) },
      },
      yAxis: { type: 'value', scale: true, axisLabel: { formatter: '{value} %' }, splitLine: { lineStyle: { color: line } } },
      series: items.map((item) => ({
        type: 'line',
        name: item.ticker,
        showSymbol: item.points.length < 2,
        data: item.points.map((p) => [p.date, p.returnPercent]),
      })),
    };
  });
}
