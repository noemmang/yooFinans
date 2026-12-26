import { CurrencyPipe, DatePipe, DecimalPipe } from '@angular/common';
import { Component, computed, inject, input, output, signal, viewChild } from '@angular/core';
import { rxResource, toSignal } from '@angular/core/rxjs-interop';
import { FormControl, FormGroup, FormGroupDirective, ReactiveFormsModule, Validators } from '@angular/forms';
import { MatButtonModule } from '@angular/material/button';
import { MatDialogModule, MatDialogRef } from '@angular/material/dialog';
import { MatButtonToggleModule } from '@angular/material/button-toggle';
import { MatFormFieldModule } from '@angular/material/form-field';
import { MatInputModule } from '@angular/material/input';
import { MatProgressBarModule } from '@angular/material/progress-bar';
import { MatSelectModule } from '@angular/material/select';
import { TranslocoDirective } from '@jsverse/transloco';
import { Observable } from 'rxjs';
import { errorCodeOf } from '../../core/api/api-error';
import { FundOrder, Holding, Instrument, Transaction } from '../../core/api/api.models';
import { InstrumentsApi } from '../../core/api/instruments-api';
import { TradingApi } from '../../core/api/trading-api';
import { LanguageService } from '../../core/i18n/language.service';
import { DateField } from '../../shared/date-field/date-field';
import { maxDecimals } from './decimals';

// Formulario de compra (por importe), venta y traspaso entre fondos (por participaciones o porcentaje); avisa con traded para recargar posiciones e historial
@Component({
  selector: 'app-trade-form',
  imports: [
    CurrencyPipe,
    DateField,
    DatePipe,
    DecimalPipe,
    MatButtonModule,
    MatButtonToggleModule,
    MatDialogModule,
    MatFormFieldModule,
    MatInputModule,
    MatProgressBarModule,
    MatSelectModule,
    ReactiveFormsModule,
    TranslocoDirective,
  ],
  templateUrl: './trade-form.html',
  styleUrl: './forms.scss',
})
export class TradeForm {
  readonly portfolioId = input.required<number>();
  readonly instruments = input.required<Instrument[]>();
  readonly holdings = input.required<Holding[]>();
  readonly traded = output<void>();

  // Solo existe dentro de una ventana emergente; mientras se envía no se puede cerrar
  protected readonly dialogRef = inject(MatDialogRef, { optional: true });
  private readonly api = inject(TradingApi);
  private readonly instrumentsApi = inject(InstrumentsApi);
  private readonly formDirective = viewChild(FormGroupDirective);
  protected readonly language = inject(LanguageService);

  protected readonly mode = signal<'BUY' | 'SELL' | 'TRANSFER'>('BUY');
  protected readonly saving = signal(false);
  protected readonly done = signal<Transaction | null>(null);
  protected readonly transferred = signal<Transaction[] | null>(null);
  protected readonly errorCode = signal<string | null>(null);
  protected readonly ordered = signal<FundOrder | null>(null);

  // Mismos límites que la API; el campo que no toca según el modo está desactivado y no se valida
  protected readonly form = new FormGroup({
    instrumentId: new FormControl<number | null>(null, Validators.required),
    toInstrumentId: new FormControl<number | null>({ value: null, disabled: true }, Validators.required),
    amount: new FormControl<number | null>(null, [
      Validators.required,
      Validators.min(0.01),
      Validators.max(10_000_000),
      maxDecimals(2),
    ]),
    shares: new FormControl<number | null>({ value: null, disabled: true }, [
      Validators.required,
      Validators.min(0.000001),
      maxDecimals(6),
    ]),
    percent: new FormControl<number | null>({ value: null, disabled: true }, [
      Validators.required,
      Validators.min(0.01),
      Validators.max(100),
      maxDecimals(2),
    ]),
    tradeDate: new FormControl('', { nonNullable: true }),
  });

  private readonly selectedId = toSignal(this.form.controls.instrumentId.valueChanges, { initialValue: null });

  private readonly targetId = toSignal(this.form.controls.toInstrumentId.valueChanges, { initialValue: null });
  private readonly date = toSignal(this.form.controls.tradeDate.valueChanges, { initialValue: '' });

  // Hora límite si el instrumento elegido es un fondo; sin fecha, la operación es una orden pendiente
  protected readonly fund = computed(() => this.instruments().find((i) => i.id === this.selectedId() && i.instrumentType === 'FUND'));
  protected readonly isOrder = computed(() => !!this.fund() && !this.date());

  // Al vender solo se ofrecen los instrumentos con posición y al traspasar, solo los fondos con posición
  protected readonly options = computed(() => {
    const mode = this.mode();
    return mode === 'BUY'
      ? this.instruments()
      : this.instruments().filter(
          (i) =>
            (mode === 'SELL' || i.instrumentType === 'FUND') && this.holdings().some((h) => h.instrumentId === i.id),
        );
  });
  // Destinos de un traspaso: cualquier otro fondo
  protected readonly targets = computed(() =>
    this.instruments().filter((i) => i.instrumentType === 'FUND' && i.id !== this.selectedId()),
  );
  // Con dos horas límite distintas vale la más temprana
  protected readonly cutoff = computed(() => {
    const target = this.mode() === 'TRANSFER' ? this.instruments().find((i) => i.id === this.targetId()) : undefined;
    const times = [this.fund(), target].map((i) => i?.orderCutoff).filter((time): time is string => !!time);
    return times.sort()[0]?.slice(0, 5) ?? '11:00';
  });
  protected readonly held = computed(() => this.holdings().find((h) => h.instrumentId === this.selectedId()));

  private readonly prices = rxResource({
    params: () => this.selectedId() ?? undefined,
    stream: ({ params }) => this.instrumentsApi.prices(params),
  });

  private readonly targetPrices = rxResource({
    params: () => (this.mode() === 'TRANSFER' ? (this.targetId() ?? undefined) : undefined),
    stream: ({ params }) => this.instrumentsApi.prices(params),
  });
  // Último cierre guardado del instrumento elegido, solo informativo
  protected readonly lastPrice = computed(() => (this.prices.hasValue() ? this.prices.value().at(-1) : undefined));

  // Forma de indicar cuánto se vende
  protected readonly sellBy = signal<'shares' | 'percent'>('shares');
  protected readonly quickPercents = [25, 50, 75, 100];

  // Solo al vender o traspasar: última operación del instrumento, porque no se puede vender antes de ella
  private readonly lastTrade = rxResource({
    params: () => {
      const instrumentId = this.selectedId();
      return this.mode() !== 'BUY' && instrumentId
        ? { id: this.portfolioId(), instrumentId, holdings: this.holdings() }
        : undefined;
    },
    stream: ({ params }) => this.api.transactions(params.id, { page: 0, instrumentId: params.instrumentId }),
  });

  // Sesiones en las que se puede operar: con precio fiable (al vender, desde la última operación del instrumento)
  protected readonly days = computed(() => {
    if (!this.prices.hasValue()) return undefined;
    const from = this.lastTrade.hasValue() ? (this.lastTrade.value().items[0]?.executionDate ?? '') : '';
    const reliable = this.prices
      .value()
      .filter((p) => p.validationStatus !== 'SUSPECT' && p.date >= from)
      .map((p) => p.date);
    if (this.mode() !== 'TRANSFER') return reliable;
    // Un traspaso necesita el valor de los dos fondos ese día
    if (!this.targetPrices.hasValue()) return undefined;
    const target = new Set(
      this.targetPrices.value().filter((p) => p.validationStatus !== 'SUSPECT').map((p) => p.date),
    );
    return reliable.filter((date) => target.has(date));
  });
  // Sin instrumento elegido no hay ningún día disponible
  protected readonly daySet = computed(() => new Set(this.days() ?? []));
  protected readonly picked = computed(() => !!this.selectedId());

  // Si el origen pasa a ser el destino elegido, el destino se vacía
  protected originChanged(instrumentId: number): void {
    if (this.form.controls.toInstrumentId.value === instrumentId) {
      this.form.controls.toInstrumentId.setValue(null);
    }
  }

  protected setSellBy(by: 'shares' | 'percent'): void {
    this.sellBy.set(by);
    this.errorCode.set(null);
    const { shares, percent } = this.form.controls;
    (by === 'shares' ? shares : percent).enable();
    (by === 'shares' ? percent : shares).disable();
  }

  // Cambia entre compra, venta y traspaso: vacía el formulario y los avisos y activa el campo que corresponde
  protected setMode(mode: 'BUY' | 'SELL' | 'TRANSFER'): void {
    this.mode.set(mode);
    this.done.set(null);
    this.ordered.set(null);
    this.transferred.set(null);
    this.errorCode.set(null);
    this.formDirective()?.resetForm({ instrumentId: null, tradeDate: '' });
    const { amount, shares, percent, toInstrumentId } = this.form.controls;
    if (mode === 'TRANSFER') {
      toInstrumentId.enable();
    } else {
      toInstrumentId.disable();
    }
    if (mode === 'BUY') {
      amount.enable();
      shares.disable();
      percent.disable();
    } else {
      amount.disable();
      this.setSellBy(this.sellBy());
    }
  }

  protected sellAll(): void {
    this.form.controls.shares.setValue(this.held()?.shares ?? null);
  }

  // Envía la operación una sola vez: mientras hay una en curso se ignoran nuevos envíos (la API no es idempotente)
  protected submit(): void {
    const { instrumentId, toInstrumentId, amount, shares, percent, tradeDate } = this.form.getRawValue();
    if (this.saving() || this.form.invalid || instrumentId === null) {
      this.form.markAllAsTouched();
      return;
    }
    this.saving.set(true);
    this.lockDialog(true);
    this.done.set(null);
    this.ordered.set(null);
    this.transferred.set(null);
    this.errorCode.set(null);
    const date = tradeDate ? { tradeDate } : {};
    const portfolio = this.portfolioId();
    const order = this.isOrder();
    let request$: Observable<Transaction | Transaction[] | FundOrder>;
    if (this.mode() === 'BUY') {
      const body = { instrumentId, amount: amount!, ...date };
      request$ = order ? this.api.buyOrder(portfolio, body) : this.api.buy(portfolio, body);
    } else if (this.mode() === 'TRANSFER') {
      const quantity = this.sellBy() === 'shares' ? { shares: shares! } : { percent: percent! };
      const body = { fromInstrumentId: instrumentId, toInstrumentId: toInstrumentId!, ...quantity, ...date };
      request$ = order ? this.api.transferOrder(portfolio, body) : this.api.transfer(portfolio, body);
    } else {
      const quantity = this.sellBy() === 'shares' ? { shares: shares! } : { percent: percent! };
      const body = { instrumentId, ...quantity, ...date };
      request$ = order ? this.api.sellOrder(portfolio, body) : this.api.sell(portfolio, body);
    }
    request$.subscribe({
      next: (result) => {
        this.formDirective()?.resetForm({ instrumentId: this.mode() === 'BUY' ? instrumentId : null, tradeDate: '' });
        if (Array.isArray(result)) {
          this.transferred.set(result);
        } else if ('valuationDate' in result) {
          this.ordered.set(result);
        } else {
          this.done.set(result);
        }
        this.saving.set(false);
        this.lockDialog(false);
        this.traded.emit();
      },
      error: (error: unknown) => {
        const code = errorCodeOf(error);
        this.errorCode.set(code);
        this.saving.set(false);
        this.lockDialog(false);
        // Sin respuesta clara la operación pudo guardarse: se recargan los datos para comprobarlo
        if (code === 'UNKNOWN') {
          this.traded.emit();
        }
      },
    });
  }

  // Impide cerrar la ventana con Escape o pulsando fuera mientras hay un envío en curso
  private lockDialog(locked: boolean): void {
    if (this.dialogRef) {
      this.dialogRef.disableClose = locked;
    }
  }
}
