import { formatCurrency, formatDate, formatNumber, getCurrencySymbol } from '@angular/common';
import { Instrument, Portfolio, PortfolioEvolution, PortfolioSummary, TaxReport, Transaction } from '../../core/api/api.models';

// Datos del informe, tal como llegan del backend
export interface ReportData {
  year: number;
  // Solo en un año pasado: cifras de su última sesión, o null si no hay ninguna
  yearEnd?: PortfolioEvolution['points'][number] | null;
  portfolio: Portfolio;
  summary: PortfolioSummary;
  transactions: Transaction[];
  tax: TaxReport;
  instruments: Instrument[];
}

// Tabla del informe; las columnas desde numericFrom son cifras y van a la derecha
export interface ReportTable {
  head: string[];
  body: string[][];
  numericFrom: number;
  // La primera columna es una fecha y no debe partirse en dos líneas
  dated?: boolean;
}

export interface ReportSection {
  title: string;
  tables: ReportTable[];
  notes: string[];
}

export type Translate = (key: string, params?: Record<string, unknown>) => string;

// Convierte los datos en secciones de texto ya formateado; no calcula ninguna cifra
export function reportSections(data: ReportData, t: Translate, lang: string): ReportSection[] {
  const { summary, tax } = data;
  const money = (value: number, currency = summary.currency, digits = '1.2-2') =>
    formatCurrency(value, lang, getCurrencySymbol(currency, 'narrow', lang), currency, digits);
  const number = (value: number, digits = '1.0-6') => formatNumber(value, lang, digits);
  const percent = (value: number) => `${number(value, '1.2-2')} %`;
  const day = (value: string) => formatDate(value, 'mediumDate', lang);
  const instruments = new Map(data.instruments.map((i) => [i.id, i]));
  const pairs = (rows: [string, string][]): ReportTable => ({ head: [], body: rows, numericFrom: 1 });

  const { year: selected, yearEnd } = data;
  const past = yearEnd !== undefined;

  const today: ReportSection = {
    title: t('report.summary'),
    notes: summary.positions.some((p) => p.priceSuspect) ? [t('dashboard.suspect')] : [],
    tables: [
      pairs([
        [t('dashboard.value'), money(summary.marketValue)],
        [t('report.totalGain'), `${money(summary.totalGain)} (${percent(summary.returnPercent)})`],
        [t('dashboard.invested'), money(summary.invested)],
        [t('dashboard.withdrawn'), money(summary.withdrawn)],
        [t('dashboard.unrealized'), money(summary.unrealizedGain)],
        [t('dashboard.realized'), money(summary.realizedGain)],
        [t('dashboard.fees'), money(summary.feesPaid)],
      ]),
    ],
  };

  // De un año pasado solo se conocen las cifras de cierre, no las posiciones
  const closed: ReportSection = {
    title: t('report.summary'),
    notes: yearEnd ? [] : [t('dashboard.noPositions')],
    tables: yearEnd
      ? [
          pairs([
            [t('report.valueAt', { date: day(yearEnd.date) }), money(yearEnd.marketValue)],
            [t('report.totalGain'), money(yearEnd.gain)],
            [t('dashboard.invested'), money(yearEnd.invested)],
            [t('dashboard.withdrawn'), money(yearEnd.withdrawn)],
          ]),
        ]
      : [],
  };

  const positions: ReportSection = {
    title: t('report.positions'),
    notes: summary.positions.length ? [] : [t('dashboard.noPositions')],
    tables: summary.positions.length
      ? [
          {
            numericFrom: 1,
            head: [
              t('trade.instrument'),
              t('detail.quantity'),
              t('detail.price'),
              t('dashboard.value'),
              t('tax.cost'),
              t('report.gain'),
              t('report.weight'),
            ],
            body: summary.positions.map((p) => [
              [p.name, instruments.get(p.instrumentId)?.isin].filter(Boolean).join('\n'),
              number(p.shares),
              `${money(p.price, summary.currency, '1.2-6')}\n${day(p.priceDate)}`,
              money(p.marketValue),
              money(p.costBasis),
              `${money(p.unrealizedGain)}\n${percent(p.returnPercent)}`,
              percent(p.weightPercent),
            ]),
          },
        ]
      : [],
  };

  const history: ReportSection = {
    title: t('detail.history'),
    notes: data.transactions.length ? [] : [t('report.noTrades', { year: selected })],
    tables: data.transactions.length
      ? [
          {
            numericFrom: 3,
            dated: true,
            head: [
              t('report.date'),
              t('report.type'),
              t('trade.instrument'),
              t('detail.quantity'),
              t('detail.price'),
              t('detail.gross'),
              t('detail.fee'),
            ],
            body: data.transactions.map((tx) => [
              day(tx.executionDate),
              t(`detail.types.${tx.type}`),
              instruments.get(tx.instrumentId)?.name ?? '',
              number(tx.shares),
              money(tx.price, tx.currency, '1.2-6'),
              money(tx.grossAmount, tx.currency),
              money(tx.fee, tx.currency),
            ]),
          },
        ]
      : [],
  };

  // Un apartado por ejercicio: sus totales y, debajo, sus ventas
  const years: ReportSection[] = tax.years.map((year) => ({
    title: `${t('tax.title')} ${year.year}`,
    notes: [
      ...(year.provisionalRules ? [t('tax.provisionalRules')] : []),
      ...(year.sales.some((s) => s.provisional) ? [`* ${t('tax.provisionalSale')}`] : []),
    ],
    tables: [
      pairs([
        [t('tax.estimated'), money(year.estimatedTax, tax.currency)],
        [t('tax.gains'), money(year.gains, tax.currency)],
        [t('tax.losses'), money(year.losses, tax.currency)],
        [t('tax.applied'), money(year.appliedPriorLosses, tax.currency)],
        [t('tax.base'), money(year.taxableBase, tax.currency)],
        [t('tax.pending'), money(year.pendingLosses, tax.currency)],
      ]),
      {
        numericFrom: 2,
        dated: true,
        head: [
          t('report.date'),
          t('trade.instrument'),
          t('detail.quantity'),
          t('tax.proceeds'),
          t('tax.cost'),
          t('tax.result'),
          t('tax.computable'),
        ],
        body: year.sales.map((sale) => [
          day(sale.date),
          [
            sale.provisional ? `${sale.name} *` : sale.name,
            sale.deferredLoss > 0 ? `${t('tax.saleDeferred')}: ${money(sale.deferredLoss, tax.currency)}` : '',
            sale.recoveredLoss > 0 ? `${t('tax.recovered')}: ${money(sale.recoveredLoss, tax.currency)}` : '',
          ]
            .filter(Boolean)
            .join('\n'),
          number(sale.shares),
          money(sale.proceeds, tax.currency),
          money(sale.cost, tax.currency),
          money(sale.result, tax.currency),
          money(sale.computableResult, tax.currency),
        ]),
      },
    ],
  }));

  // El aviso de que es orientativa acompaña siempre a la estimación
  const closing: ReportSection = {
    title: tax.years.length ? '' : `${t('tax.title')} ${selected}`,
    tables: [],
    notes: [
      ...(tax.years.length ? [] : [t('report.noSales', { year: selected })]),
      ...(!past && tax.pendingDeferredLoss > 0
        ? [t('tax.deferred', { amount: money(tax.pendingDeferredLoss, tax.currency) })]
        : []),
      t('tax.disclaimer'),
    ],
  };

  return [...(past ? [closed] : [today, positions]), history, ...years, closing];
}
