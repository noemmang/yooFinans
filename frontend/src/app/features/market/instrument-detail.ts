import { CurrencyPipe, DatePipe, DecimalPipe, NgTemplateOutlet } from '@angular/common';
import { Component, computed, inject } from '@angular/core';
import { rxResource } from '@angular/core/rxjs-interop';
import { MatCardModule } from '@angular/material/card';
import { ActivatedRoute } from '@angular/router';
import { TranslocoDirective } from '@jsverse/transloco';
import type { EChartsCoreOption } from 'echarts/core';
import { NgxEchartsDirective } from 'ngx-echarts';
import { errorCodeOf } from '../../core/api/api-error';
import { InstrumentsApi } from '../../core/api/instruments-api';
import { LanguageService } from '../../core/i18n/language.service';
import { Viewport } from '../../core/layout/viewport';
import { Loading } from '../../shared/loading/loading';
import { themeColor } from '../../core/theme/theme-color';
import { InstrumentAbout } from './instrument-about';
import { CloseTooltipOutside } from '../../shared/chart-tooltip/close-tooltip-outside';

// Detalle de un instrumento: sus datos, variaciones y gráfico de cierres diarios
@Component({
  selector: 'app-instrument-detail',
  imports: [
    InstrumentAbout,
    CurrencyPipe,
    DatePipe,
    DecimalPipe,
    NgTemplateOutlet,
    MatCardModule,
    Loading,
    CloseTooltipOutside,
    NgxEchartsDirective,
    TranslocoDirective,
  ],
  templateUrl: './instrument-detail.html',
  styleUrl: './instrument-detail.scss',
})
export class InstrumentDetail {
  private readonly api = inject(InstrumentsApi);
  protected readonly language = inject(LanguageService);
  protected readonly viewport = inject(Viewport);
  private readonly id = Number(inject(ActivatedRoute).snapshot.paramMap.get('id'));
  protected readonly periods = ['weekChange', 'monthChange', 'yearChange'] as const;

  private readonly market = rxResource({ stream: () => this.api.market() });
  protected readonly prices = rxResource({ stream: () => this.api.prices(this.id) });

  // Ficha del instrumento dentro del listado de mercado
  protected readonly instrument = computed(() =>
    this.market.hasValue() ? this.market.value().find((i) => i.instrumentId === this.id) : undefined,
  );

  protected readonly loading = computed(() => this.market.isLoading() || this.prices.isLoading());

  // Código de error de la API; un id desconocido responde INSTRUMENT_NOT_FOUND
  protected readonly errorCode = computed(() => {
    const error = this.prices.error() ?? this.market.error();
    return error ? errorCodeOf(error) : null;
  });

  // Opciones del gráfico de líneas: fechas en X, cierre en Y sin forzar el cero y zoom por rango; los colores salen de los tokens del tema
  protected readonly chartOptions = computed<EChartsCoreOption>(() => {
    const prices = this.prices.hasValue() ? this.prices.value() : [];
    const primary = themeColor('--mat-sys-primary');
    const text = themeColor('--mat-sys-on-surface-variant');
    const line = themeColor('--mat-sys-outline-variant');
    const mobile = this.viewport.mobile();
    const day = new Intl.DateTimeFormat(this.language.current(), { day: 'numeric', month: 'short', timeZone: 'UTC' });
    return {
      color: [primary],
      textStyle: { color: text },
      grid: { left: 0, right: 8, top: 12, bottom: mobile ? 36 : 64, containLabel: true },
      tooltip: {
        trigger: 'axis',
        confine: true,
        backgroundColor: themeColor('--mat-sys-surface-container-high'),
        borderColor: line,
        textStyle: { color: themeColor('--mat-sys-on-surface') },
      },
      xAxis: {
        type: 'category',
        data: prices.map((p) => p.date),
        axisLine: { lineStyle: { color: line } },
        axisLabel: { color: text, hideOverlap: true, formatter: (date: string) => day.format(new Date(date)) },
      },
      yAxis: { type: 'value', scale: true, axisLabel: { color: text }, splitLine: { lineStyle: { color: line } } },
      dataZoom: [
        // Sin zoom 'inside': retiene la rueda y el dedo y la página no se puede desplazar sobre el gráfico
        {
          type: 'slider',
          // Barra fina y sin el asa superior
          ...(mobile ? { height: 24, bottom: 4, showDetail: false } : {}),
          brushSelect: false,
          moveHandleSize: 0,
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

// Convierte un color #rrggbb en rgba con la transparencia indicada
function withAlpha(hex: string, alpha: number): string {
  const value = parseInt(hex.slice(1), 16);
  return `rgba(${(value >> 16) & 255}, ${(value >> 8) & 255}, ${value & 255}, ${alpha})`;
}
