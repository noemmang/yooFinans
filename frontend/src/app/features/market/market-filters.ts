import { MarketInstrument } from '../../core/api/api.models';

export type Period = 'dayChange' | 'monthChange' | 'quarterChange';
export type Trend = 'up' | 'down' | 'flat' | 'none';
export type Sort = 'name' | 'best' | 'worst';

// Filtros del listado; cadena vacía significa todos
export interface MarketFilters {
  text: string;
  type: MarketInstrument['instrumentType'] | '';
  trend: Trend | '';
  period: Period;
  sort: Sort;
}

export const DEFAULT_FILTERS: MarketFilters = { text: '', type: '', trend: '', period: 'monthChange', sort: 'name' };

// Tendencia según el signo de la variación que ya calculó el backend
export function trendOf(change: number | null): Trend {
  if (change === null) {
    return 'none';
  }
  return change > 0 ? 'up' : change < 0 ? 'down' : 'flat';
}

// Devuelve las filas que cumplen los filtros, ordenadas; las que no tienen dato van al final al ordenar por variación
export function filterMarket(items: MarketInstrument[], filters: MarketFilters): MarketInstrument[] {
  const text = normalize(filters.text.trim());
  const { period, sort } = filters;
  return items
    .filter(
      (i) =>
        (!text || normalize(`${i.ticker} ${i.name} ${i.isin} ${i.trackedIndex ?? ''}`).includes(text)) &&
        (!filters.type || i.instrumentType === filters.type) &&
        (!filters.trend || trendOf(i[period]) === filters.trend),
    )
    .sort((a, b) => {
      if (sort === 'name') {
        return a.name.localeCompare(b.name);
      }
      const x = a[period];
      const y = b[period];
      if (x === null || y === null) {
        return Number(x === null) - Number(y === null);
      }
      return sort === 'best' ? y - x : x - y;
    });
}

// Minúsculas y sin acentos, para buscar con o sin tildes
function normalize(value: string): string {
  return value.normalize('NFD').replace(/\p{Diacritic}/gu, '').toLowerCase();
}
