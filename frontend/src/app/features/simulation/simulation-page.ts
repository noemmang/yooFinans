import { CurrencyPipe, DatePipe, DecimalPipe } from '@angular/common';
import { Component, computed, inject, signal } from '@angular/core';
import { rxResource, toSignal } from '@angular/core/rxjs-interop';
import { MatButtonModule } from '@angular/material/button';
import { MatCardModule } from '@angular/material/card';
import { MatDialog } from '@angular/material/dialog';
import { MatProgressBarModule } from '@angular/material/progress-bar';
import { TranslocoDirective, TranslocoService } from '@jsverse/transloco';
import type { EChartsCoreOption } from 'echarts/core';
import { NgxEchartsDirective } from 'ngx-echarts';
import { forkJoin } from 'rxjs';
import { errorCodeOf } from '../../core/api/api-error';
import { InstrumentsApi } from '../../core/api/instruments-api';
import { SimulationsApi } from '../../core/api/simulations-api';
import { LanguageService } from '../../core/i18n/language.service';
import { themeColor } from '../../core/theme/theme-color';
import { SimulationForm, SimulationFormData } from './simulation-form';
import { SimulationSetup, toRequests } from './simulation-request';

// Pantalla de simulación: configura uno o dos repartos y compara lo que devuelve el backend
@Component({
  selector: 'app-simulation-page',
  imports: [
    CurrencyPipe,
    DatePipe,
    DecimalPipe,
    MatButtonModule,
    MatCardModule,
    MatProgressBarModule,
    NgxEchartsDirective,
    TranslocoDirective,
  ],
  templateUrl: './simulation-page.html',
  styleUrl: './simulation-page.scss',
})
export class SimulationPage {
  private readonly api = inject(SimulationsApi);
  private readonly dialog = inject(MatDialog);
  private readonly transloco = inject(TranslocoService);
  private readonly instrumentsApi = inject(InstrumentsApi);
  protected readonly language = inject(LanguageService);

  protected readonly instruments = rxResource({ stream: () => this.instrumentsApi.list() });
  private readonly setup = signal<SimulationSetup | undefined>(undefined);

  // Una llamada por reparto; se muestran cuando han llegado todas
  protected readonly results = rxResource({
    params: () => this.setup(),
    stream: ({ params }) =>
      forkJoin(toRequests(params).map((request) => this.api.periodic(request))),
  });

  protected readonly errorCode = computed(() => {
    const error = this.instruments.error() ?? this.results.error();
    return error ? errorCodeOf(error) : null;
  });

  // Cada reparto con su nombre (A o B), su composición en texto y su resultado
  protected readonly columns = computed(() => {
    const setup = this.setup();
    if (!setup || !this.results.hasValue() || !this.instruments.hasValue()) {
      return [];
    }
    const tickers = new Map(this.instruments.value().map((i) => [i.id, i.ticker]));
    const requests = toRequests(setup);
    return this.results.value().map((result, i) => ({
      name: i === 0 ? 'A' : 'B',
      mix: requests[i].allocations
        .map((a) => `${tickers.get(a.instrumentId)} ${a.percent} %`)
        .join(' + '),
      result,
    }));
  });

  // Si A y B no cubren las mismas fechas o aportaciones, compararlos engaña y se avisa
  protected readonly differentPeriods = computed(() => {
    const [a, b] = this.columns().map((c) => c.result);
    return (
      !!b && (a.startDate !== b.startDate || a.endDate !== b.endDate || a.invested !== b.invested)
    );
  });

  // Se vuelven a pintar las etiquetas al cambiar de idioma
  private readonly translations = toSignal(this.transloco.selectTranslation());

  // Valor (línea continua) y total pagado (discontinua) de cada reparto en cada aportación
  protected readonly chartOptions = computed<EChartsCoreOption>(() => {
    this.translations();
    const columns = this.columns();
    const locale = this.language.current();
    const money = new Intl.NumberFormat(locale, { style: 'currency', currency: 'EUR' });
    const number = new Intl.NumberFormat(locale);
    const day = new Intl.DateTimeFormat(locale, {
      month: 'short',
      year: '2-digit',
      timeZone: 'UTC',
    });
    const colors = [themeColor('--mat-sys-primary'), themeColor('--mat-sys-on-surface')];
    const line = themeColor('--mat-sys-outline-variant');
    const text = themeColor('--mat-sys-on-surface-variant');
    const dates = [...new Set(columns.flatMap((c) => c.result.points.map((p) => p.date)))].sort();
    return {
      textStyle: { color: text },
      grid: { left: 8, right: 16, top: 16, bottom: 8, containLabel: true },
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
        data: dates,
        axisLine: { lineStyle: { color: line } },
        axisLabel: { color: text, formatter: (date: string) => day.format(new Date(date)) },
      },
      yAxis: {
        type: 'value',
        scale: true,
        splitLine: { lineStyle: { color: line } },
        axisLabel: { color: text, formatter: (value: number) => number.format(value) },
      },
      series: columns.flatMap((column, i) =>
        (['value', 'paid'] as const).map((key) => ({
          name: `${column.name}: ${this.transloco.translate('simulation.' + key)}`,
          type: 'line',
          color: colors[i],
          lineStyle: { type: key === 'paid' ? 'dashed' : 'solid' },
          connectNulls: true,
          showSymbol: dates.length < 2,
          data: dates.map(
            (date) => column.result.points.find((p) => p.date === date)?.[key] ?? null,
          ),
        })),
      ),
    };
  });

  protected configure(): void {
    if (!this.instruments.hasValue()) {
      return;
    }
    const data: SimulationFormData = {
      instruments: this.instruments.value(),
      previous: this.setup(),
    };
    this.dialog
      .open(SimulationForm, { data, width: '720px', maxWidth: '94vw', maxHeight: '96vh' })
      .afterClosed()
      .subscribe((setup?: SimulationSetup | '') => {
        if (setup) {
          this.setup.set(setup);
        }
      });
  }
}
