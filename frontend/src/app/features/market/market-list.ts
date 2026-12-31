import { CurrencyPipe, DecimalPipe, NgTemplateOutlet } from '@angular/common';
import { Component, TemplateRef, computed, inject, signal } from '@angular/core';
import { rxResource } from '@angular/core/rxjs-interop';
import { MatBottomSheet, MatBottomSheetModule } from '@angular/material/bottom-sheet';
import { MatButtonModule } from '@angular/material/button';
import { MatCardModule } from '@angular/material/card';
import { MatDialog } from '@angular/material/dialog';
import { MatButtonToggleModule } from '@angular/material/button-toggle';
import { MatMenuModule } from '@angular/material/menu';
import { Router, RouterLink } from '@angular/router';
import { TranslocoDirective } from '@jsverse/transloco';
import { errorCodeOf } from '../../core/api/api-error';
import { InstrumentsApi } from '../../core/api/instruments-api';
import { LanguageService } from '../../core/i18n/language.service';
import { Viewport } from '../../core/layout/viewport';
import { Icon } from '../../shared/icon/icon';
import { Loading } from '../../shared/loading/loading';
import { openCompareForm } from './compare-form';
import { DEFAULT_FILTERS, MarketFilters, filterMarket, trendOf } from './market-filters';

// Listado de mercado con buscador, filtros y orden; cada fila abre el detalle del instrumento
@Component({
  selector: 'app-market-list',
  imports: [
    CurrencyPipe,
    DecimalPipe,
    Icon,
    MatBottomSheetModule,
    NgTemplateOutlet,
    MatButtonModule,
    MatButtonToggleModule,
    MatCardModule,
    MatMenuModule,
    Loading,
    RouterLink,
    TranslocoDirective,
  ],
  templateUrl: './market-list.html',
  styleUrl: './market-list.scss',
})
export class MarketList {
  private readonly api = inject(InstrumentsApi);
  protected readonly language = inject(LanguageService);
  private readonly dialog = inject(MatDialog);
  private readonly router = inject(Router);
  private readonly bottomSheet = inject(MatBottomSheet);
  protected readonly viewport = inject(Viewport);
  protected readonly trendOf = trendOf;
  protected readonly periods = ['dayChange', 'monthChange', 'quarterChange'] as const;
  protected readonly sorts = ['name', 'best', 'worst'] as const;

  protected readonly market = rxResource({ stream: () => this.api.market() });
  protected readonly filters = signal<MarketFilters>(DEFAULT_FILTERS);

  protected readonly rows = computed(() => (this.market.hasValue() ? filterMarket(this.market.value(), this.filters()) : []));

  protected readonly errorCode = computed(() => {
    const error = this.market.error();
    return error ? errorCodeOf(error) : null;
  });

  protected readonly canCompare = computed(() => this.market.hasValue() && this.market.value().length > 1);

  // Marca el botón de filtros cuando tipo, periodo u orden no son los de partida
  protected readonly changed = computed(() => {
    const { type, period, sort } = this.filters();
    return type !== DEFAULT_FILTERS.type || period !== DEFAULT_FILTERS.period || sort !== DEFAULT_FILTERS.sort;
  });

  protected openFilters(content: TemplateRef<unknown>): void {
    this.bottomSheet.open(content);
  }

  protected closeFilters(): void {
    this.bottomSheet.dismiss();
  }

  // Pide qué comparar y abre la comparación
  protected compare(): void {
    openCompareForm(this.dialog, this.market.value() ?? []).subscribe(
      (ids) => void this.router.navigate(['/market/compare'], { queryParams: { ids: ids.join(',') } }),
    );
  }

  // Cambia un filtro conservando los demás
  protected update(change: Partial<MarketFilters>): void {
    this.filters.update((filters) => ({ ...filters, ...change }));
  }

  protected clear(): void {
    this.filters.set(DEFAULT_FILTERS);
  }
}
