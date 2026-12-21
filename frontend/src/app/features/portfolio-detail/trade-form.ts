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
import { errorCodeOf } from '../../core/api/api-error';
import { Holding, Instrument, Transaction } from '../../core/api/api.models';
import { InstrumentsApi } from '../../core/api/instruments-api';
import { TradingApi } from '../../core/api/trading-api';
import { LanguageService } from '../../core/i18n/language.service';
import { maxDecimals } from './decimals';

// Formulario de compra (por importe) y venta (por participaciones); avisa con traded para recargar saldo, posiciones e historial
@Component({
  selector: 'app-trade-form',
  imports: [
    CurrencyPipe,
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

  protected readonly mode = signal<'BUY' | 'SELL'>('BUY');
  protected readonly saving = signal(false);
  protected readonly done = signal<Transaction | null>(null);
  protected readonly errorCode = signal<string | null>(null);

  // Mismos límites que la API; el campo que no toca según el modo está desactivado y no se valida
  protected readonly form = new FormGroup({
    instrumentId: new FormControl<number | null>(null, Validators.required),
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
    tradeDate: new FormControl('', { nonNullable: true }),
  });

  private readonly selectedId = toSignal(this.form.controls.instrumentId.valueChanges, { initialValue: null });

  // Al vender solo se ofrecen los instrumentos con posición
  protected readonly options = computed(() =>
    this.mode() === 'BUY'
      ? this.instruments()
      : this.instruments().filter((i) => this.holdings().some((h) => h.instrumentId === i.id)),
  );

  protected readonly held = computed(() => this.holdings().find((h) => h.instrumentId === this.selectedId()));

  private readonly prices = rxResource({
    params: () => this.selectedId() ?? undefined,
    stream: ({ params }) => this.instrumentsApi.prices(params),
  });

  // Último cierre guardado del instrumento elegido, solo informativo
  protected readonly lastPrice = computed(() => (this.prices.hasValue() ? this.prices.value().at(-1) : undefined));

  // Cambia entre compra y venta: vacía el formulario y los avisos y activa el campo que corresponde
  protected setMode(mode: 'BUY' | 'SELL'): void {
    this.mode.set(mode);
    this.done.set(null);
    this.errorCode.set(null);
    this.formDirective()?.resetForm({ instrumentId: null, tradeDate: '' });
    const { amount, shares } = this.form.controls;
    (mode === 'BUY' ? amount : shares).enable();
    (mode === 'BUY' ? shares : amount).disable();
  }

  protected sellAll(): void {
    this.form.controls.shares.setValue(this.held()?.shares ?? null);
  }

  // Envía la operación una sola vez: mientras hay una en curso se ignoran nuevos envíos (la API no es idempotente)
  protected submit(): void {
    const { instrumentId, amount, shares, tradeDate } = this.form.getRawValue();
    if (this.saving() || this.form.invalid || instrumentId === null) {
      this.form.markAllAsTouched();
      return;
    }
    this.saving.set(true);
    this.lockDialog(true);
    this.done.set(null);
    this.errorCode.set(null);
    const date = tradeDate ? { tradeDate } : {};
    const request$ =
      this.mode() === 'BUY'
        ? this.api.buy(this.portfolioId(), { instrumentId, amount: amount!, ...date })
        : this.api.sell(this.portfolioId(), { instrumentId, shares: shares!, ...date });
    request$.subscribe({
      next: (transaction) => {
        this.formDirective()?.resetForm({ instrumentId: this.mode() === 'BUY' ? instrumentId : null, tradeDate: '' });
        this.done.set(transaction);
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
