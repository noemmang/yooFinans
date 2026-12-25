import { CurrencyPipe, DatePipe, DecimalPipe } from '@angular/common';
import { Component, DestroyRef, computed, inject } from '@angular/core';
import { rxResource, toSignal } from '@angular/core/rxjs-interop';
import { MatButtonModule } from '@angular/material/button';
import { MatCardModule } from '@angular/material/card';
import { MatDialog } from '@angular/material/dialog';
import { MatProgressBarModule } from '@angular/material/progress-bar';
import { ActivatedRoute, Router } from '@angular/router';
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
import { openSimulationForm } from './open-simulation-form';
import { SaveSimulationForm } from './save-simulation-form';
import { SimulationDraft } from './simulation-draft';
import { toRequests, toSetup } from './simulation-request';

// Detalle de una simulación: la guardada de la ruta o, en /simulation/new, la que está sin guardar
@Component({
  selector: 'app-simulation-detail',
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
  templateUrl: './simulation-detail.html',
  styleUrl: './simulation-detail.scss',
})
export class SimulationDetail {
  private readonly api = inject(SimulationsApi);
  private readonly dialog = inject(MatDialog);
  private readonly router = inject(Router);
  private readonly transloco = inject(TranslocoService);
  private readonly instrumentsApi = inject(InstrumentsApi);
  private readonly draft = inject(SimulationDraft);
  protected readonly language = inject(LanguageService);

  // Sin id es la simulación sin guardar
  private readonly id = Number(inject(ActivatedRoute).snapshot.paramMap.get('id')) || null;
  protected readonly unsaved = this.id === null;

  protected readonly instruments = rxResource({ stream: () => this.instrumentsApi.list() });
  private readonly saved = rxResource({
    params: () => this.id ?? undefined,
    stream: () => this.api.saved(),
  });

  private readonly setup = computed(() => {
    if (this.unsaved) {
      return this.draft.setup();
    }
    const found = this.saved.hasValue() ? this.saved.value().find((s) => s.id === this.id) : undefined;
    return found && toSetup(found);
  });

  // Una llamada por reparto; se muestran cuando han llegado todas
  protected readonly results = rxResource({
    params: () => this.setup(),
    stream: ({ params }) => forkJoin(toRequests(params).map((request) => this.api.periodic(request))),
  });

  protected readonly loading = computed(
    () => this.instruments.isLoading() || this.saved.isLoading() || this.results.isLoading(),
  );

  protected readonly errorCode = computed(() => {
    const error = this.instruments.error() ?? this.saved.error() ?? this.results.error();
    if (error) {
      return errorCodeOf(error);
    }
    return !this.unsaved && this.saved.hasValue() && !this.setup() ? 'SIMULATION_NOT_FOUND' : null;
  });

  // Cada reparto con su nombre (A o B), su composición en texto y su resultado
  protected readonly columns = computed(() => {
    const setup = this.setup();
    if (!setup || !this.results.hasValue() || !this.instruments.hasValue()) {
      return [];
    }
    const names = new Map(this.instruments.value().map((i) => [i.id, i.name]));
    const requests = toRequests(setup);
    return this.results.value().map((result, i) => ({
      name: i === 0 ? 'A' : 'B',
      mix: requests[i].allocations.map((a) => `${a.percent} % ${names.get(a.instrumentId)}`).join(' + '),
      result,
    }));
  });

  // Al salir se olvida lo que no se guardó; si se recarga la página ya no hay nada que enseñar
  constructor() {
    if (this.unsaved) {
      if (!this.draft.setup()) {
        void this.router.navigateByUrl('/simulation', { replaceUrl: true });
      }
      inject(DestroyRef).onDestroy(() => this.draft.setup.set(undefined));
    }
  }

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

  // Cambia la simulación sin guardar
  protected edit(): void {
    if (!this.instruments.hasValue()) {
      return;
    }
    openSimulationForm(this.dialog, this.instruments.value(), this.draft.setup()).subscribe((setup) =>
      this.draft.setup.set(setup),
    );
  }

  // Al guardar pasa a ser una simulación con su propia dirección
  protected save(): void {
    this.dialog
      .open(SaveSimulationForm, { data: this.draft.setup(), width: '440px', maxWidth: '94vw' })
      .afterClosed()
      .subscribe((saved?: SavedSimulation | '') => {
        if (saved) {
          void this.router.navigate(['/simulation', saved.id], { replaceUrl: true });
        }
      });
  }
}
