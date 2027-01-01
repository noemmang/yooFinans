import { DatePipe, DecimalPipe } from '@angular/common';
import { Component, computed, inject } from '@angular/core';
import { rxResource, toSignal } from '@angular/core/rxjs-interop';
import { MatButtonModule } from '@angular/material/button';
import { MatCardModule } from '@angular/material/card';
import { MatDialog } from '@angular/material/dialog';
import { ActivatedRoute, Router, RouterLink } from '@angular/router';
import { TranslocoDirective } from '@jsverse/transloco';
import type { EChartsCoreOption } from 'echarts/core';
import { NgxEchartsDirective } from 'ngx-echarts';
import { map } from 'rxjs';
import { errorCodeOf } from '../../core/api/api-error';
import { InstrumentsApi } from '../../core/api/instruments-api';
import { LanguageService } from '../../core/i18n/language.service';
import { themeColor } from '../../core/theme/theme-color';
import { Loading } from '../../shared/loading/loading';
import { openCompareForm } from './compare-form';
import { INSTRUMENT_FACTS } from './instrument-facts';
import { CloseTooltipOutside } from '../../shared/chart-tooltip/close-tooltip-outside';

// Comparación histórica: la selección va en la dirección (?ids=1,2) para poder recargarla o compartirla
@Component({
  selector: 'app-compare-page',
  imports: [
    DatePipe,
    DecimalPipe,
    Loading,
    MatButtonModule,
    MatCardModule,
    CloseTooltipOutside,
    NgxEchartsDirective,
    RouterLink,
    TranslocoDirective,
  ],
  templateUrl: './compare-page.html',
  styleUrl: './compare-page.scss',
})
export class ComparePage {
  private readonly api = inject(InstrumentsApi);
  private readonly dialog = inject(MatDialog);
  private readonly router = inject(Router);
  protected readonly language = inject(LanguageService);

  private readonly ids = toSignal(
    inject(ActivatedRoute).queryParamMap.pipe(
      map((params) => (params.get('ids') ?? '').split(',').filter(Boolean).map(Number)),
    ),
    { requireSync: true },
  );

  private readonly market = rxResource({ stream: () => this.api.market() });
  private readonly comparison = rxResource({
    params: () => this.ids(),
    stream: ({ params }) => this.api.compare(params),
  });

  protected readonly loading = computed(() => this.market.isLoading() || this.comparison.isLoading());

  protected readonly errorCode = computed(() => {
    const error = this.comparison.error() ?? this.market.error();
    return error ? errorCodeOf(error) : null;
  });

  // Une cada serie con la ficha del instrumento y el color que la identifica
  protected readonly result = computed(() => {
    if (!this.market.hasValue() || !this.comparison.hasValue()) {
      return null;
    }
    const market = this.market.value();
    const { from, to, series } = this.comparison.value();
    return {
      from,
      to,
      items: series.flatMap((s, index) => {
        const instrument = market.find((i) => i.instrumentId === s.instrumentId);
        const color = `--app-series-${index + 1}`;
        return instrument ? [{ ...s, instrument, color, facts: INSTRUMENT_FACTS[instrument.isin] }] : [];
      }),
    };
  });

  protected readonly chartOptions = computed<EChartsCoreOption>(() => {
    const items = this.result()?.items ?? [];
    const text = themeColor('--mat-sys-on-surface-variant');
    const line = themeColor('--mat-sys-outline-variant');
    const number = new Intl.NumberFormat(this.language.current(), { minimumFractionDigits: 2, maximumFractionDigits: 2 });
    const date = new Intl.DateTimeFormat(this.language.current(), { day: 'numeric', month: 'short' });
    return {
      color: items.map((item) => themeColor(item.color)),
      textStyle: { color: text },
      grid: { left: 0, right: 8, top: 12, bottom: 0, containLabel: true },
      tooltip: {
        trigger: 'axis',
        confine: true,
        backgroundColor: themeColor('--mat-sys-surface-container-high'),
        borderColor: line,
        textStyle: { color: themeColor('--mat-sys-on-surface') },
        valueFormatter: (value: number) => `${number.format(value)} %`,
      },
      xAxis: { type: 'time', axisLine: { lineStyle: { color: line } }, axisLabel: { color: text, hideOverlap: true, formatter: (value: number) => date.format(value) } },
      yAxis: { type: 'value', scale: true, axisLabel: { color: text, formatter: '{value} %' }, splitLine: { lineStyle: { color: line } } },
      series: items.map((item) => ({
        type: 'line',
        name: item.instrument.ticker,
        showSymbol: false,
        data: item.points.map((p) => [p.date, p.change]),
      })),
    };
  });

  // Vuelve a abrir la ventana con lo elegido marcado
  protected change(): void {
    openCompareForm(this.dialog, this.market.value() ?? [], this.ids()).subscribe(
      (ids) => void this.router.navigate(['/market/compare'], { queryParams: { ids: ids.join(',') } }),
    );
  }
}
