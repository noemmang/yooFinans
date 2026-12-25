import { CurrencyPipe, DatePipe, DecimalPipe } from '@angular/common';
import { Component, ElementRef, computed, effect, inject, signal, viewChild } from '@angular/core';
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
import { SavedSimulation } from '../../core/api/api.models';
import { InstrumentsApi } from '../../core/api/instruments-api';
import { SimulationsApi } from '../../core/api/simulations-api';
import { LanguageService } from '../../core/i18n/language.service';
import { themeColor } from '../../core/theme/theme-color';
import { confirmDelete } from '../../shared/confirm-dialog/confirm-dialog';
import { SaveSimulationForm } from './save-simulation-form';
import { SimulationForm, SimulationFormData } from './simulation-form';
import { SimulationSetup, toRequests, toSetup } from './simulation-request';

// Pantalla de simulación: guardadas en tarjetas, alta con «+» y comparación de lo que devuelve el backend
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
  styleUrls: ['../../shared/card-grid.scss', './simulation-page.scss'],
})
export class SimulationPage {
  private readonly api = inject(SimulationsApi);
  private readonly dialog = inject(MatDialog);
  private readonly transloco = inject(TranslocoService);
  private readonly instrumentsApi = inject(InstrumentsApi);
  protected readonly language = inject(LanguageService);

  protected readonly instruments = rxResource({ stream: () => this.instrumentsApi.list() });
  private readonly setup = signal<SimulationSetup | undefined>(undefined);

  protected readonly saved = rxResource({ stream: () => this.api.saved() });
  // Id de la guardada que se está viendo; null si lo que se ve está sin guardar
  protected readonly selectedId = signal<number | null>(null);
  private readonly actionError = signal<string | null>(null);
  private readonly resultsStart = viewChild<ElementRef<HTMLElement>>('results');

  // Cada guardada con sus repartos en texto
  protected readonly cards = computed(() => {
    if (!this.saved.hasValue()) {
      return [];
    }
    const names = this.names();
    return this.saved.value().map((simulation) => ({
      simulation,
      mixes: (['a', 'b'] as const)
        .map((side) => ({
          name: side.toUpperCase(),
          text: simulation.weights
            .filter((w) => w[side])
            .map((w) => `${w[side]} % ${names.get(w.instrumentId) ?? ''}`)
            .join(' + '),
        }))
        .filter((mix) => mix.text),
    }));
  });

  private readonly names = computed(
    () => new Map(this.instruments.hasValue() ? this.instruments.value().map((i) => [i.id, i.name]) : []),
  );

  // Al llegar un resultado, lleva la vista hasta él
  constructor() {
    effect(() => this.resultsStart()?.nativeElement.scrollIntoView?.({ behavior: 'smooth', block: 'start' }));
  }

  // Una llamada por reparto; se muestran cuando han llegado todas
  protected readonly results = rxResource({
    params: () => this.setup(),
    stream: ({ params }) =>
      forkJoin(toRequests(params).map((request) => this.api.periodic(request))),
  });

  protected readonly errorCode = computed(() => {
    const error = this.instruments.error() ?? this.saved.error() ?? this.results.error();
    return error ? errorCodeOf(error) : this.actionError();
  });

  // Cada reparto con su nombre (A o B), su composición en texto y su resultado
  protected readonly columns = computed(() => {
    const setup = this.setup();
    if (!setup || !this.results.hasValue() || !this.instruments.hasValue()) {
      return [];
    }
    const names = this.names();
    const requests = toRequests(setup);
    return this.results.value().map((result, i) => ({
      name: i === 0 ? 'A' : 'B',
      mix: requests[i].allocations
        .map((a) => `${a.percent} % ${names.get(a.instrumentId)}`)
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
          this.selectedId.set(null);
          this.setup.set(setup);
        }
      });
  }

  protected show(simulation: SavedSimulation): void {
    this.actionError.set(null);
    this.selectedId.set(simulation.id);
    this.setup.set(toSetup(simulation));
  }

  protected save(): void {
    this.dialog
      .open(SaveSimulationForm, { data: this.setup(), width: '440px', maxWidth: '94vw' })
      .afterClosed()
      .subscribe((saved?: SavedSimulation | '') => {
        if (saved) {
          this.selectedId.set(saved.id);
          this.saved.reload();
        }
      });
  }

  protected delete(simulation: SavedSimulation): void {
    confirmDelete(this.dialog, {
      title: 'simulation.delete.title',
      message: 'simulation.delete.message',
      confirm: 'simulation.delete.confirm',
      params: { name: simulation.name },
    }).subscribe(() => {
      this.actionError.set(null);
      this.api.delete(simulation.id).subscribe({
        next: () => {
          // Si se estaba viendo, se quitan sus resultados
          if (this.selectedId() === simulation.id) {
            this.selectedId.set(null);
            this.setup.set(undefined);
          }
          this.saved.reload();
        },
        error: (error: unknown) => {
          this.actionError.set(errorCodeOf(error));
          this.saved.reload();
        },
      });
    });
  }
}
