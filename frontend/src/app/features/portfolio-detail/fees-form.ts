import { Component, OnInit, inject, input, output, signal } from '@angular/core';
import { FormControl, FormGroup, ReactiveFormsModule, Validators } from '@angular/forms';
import { MatButtonModule } from '@angular/material/button';
import { MatDialogModule, MatDialogRef } from '@angular/material/dialog';
import { MatFormFieldModule } from '@angular/material/form-field';
import { MatInputModule } from '@angular/material/input';
import { TranslocoDirective } from '@jsverse/transloco';
import { errorCodeOf } from '../../core/api/api-error';
import { Portfolio } from '../../core/api/api.models';
import { PortfoliosApi } from '../../core/api/portfolios-api';
import { maxDecimals } from './decimals';

// Control obligatorio de una comisión con su máximo y sus decimales
function fee(max: number, decimals: number): FormControl<number | null> {
  return new FormControl<number | null>(null, [
    Validators.required,
    Validators.min(0),
    Validators.max(max),
    maxDecimals(decimals),
  ]);
}

// Formulario de comisiones de la cartera (fijo y porcentaje de compra y de venta)
@Component({
  selector: 'app-fees-form',
  imports: [MatButtonModule, MatDialogModule, MatFormFieldModule, MatInputModule, ReactiveFormsModule, TranslocoDirective],
  templateUrl: './fees-form.html',
  styleUrl: './forms.scss',
})
export class FeesForm implements OnInit {
  readonly portfolio = input.required<Portfolio>();
  readonly updated = output<void>();

  // Solo existe dentro de una ventana emergente; mientras se envía no se puede cerrar
  protected readonly dialogRef = inject(MatDialogRef, { optional: true });
  private readonly api = inject(PortfoliosApi);
  protected readonly saving = signal(false);
  protected readonly errorCode = signal<string | null>(null);

  protected readonly form = new FormGroup({
    buyFixed: fee(1000, 2),
    buyPercent: fee(10, 4),
    sellFixed: fee(1000, 2),
    sellPercent: fee(10, 4),
  });

  protected readonly fields = [
    { name: 'buyFixed', max: 1000, decimals: 2 },
    { name: 'buyPercent', max: 10, decimals: 4 },
    { name: 'sellFixed', max: 1000, decimals: 2 },
    { name: 'sellPercent', max: 10, decimals: 4 },
  ] as const;

  // Rellena el formulario con las comisiones actuales
  ngOnInit(): void {
    this.form.reset(this.portfolio().fees);
  }

  // Un campo dejado vacío vale 0; un texto que no es un número se deja para que salga el error
  protected fillZero(name: keyof typeof this.form.controls, event: Event): void {
    const control = this.form.controls[name];
    if (control.value === null && !(event.target as HTMLInputElement).validity.badInput) {
      control.setValue(0);
    }
  }

  protected save(): void {
    const { buyFixed, buyPercent, sellFixed, sellPercent } = this.form.getRawValue();
    if (this.saving() || this.form.invalid) {
      this.form.markAllAsTouched();
      return;
    }
    this.saving.set(true);
    this.lockDialog(true);
    this.errorCode.set(null);
    const fees = { buyFixed: buyFixed!, buyPercent: buyPercent!, sellFixed: sellFixed!, sellPercent: sellPercent! };
    this.api.updateFees(this.portfolio().id, fees).subscribe({
      next: () => {
        this.saving.set(false);
        this.updated.emit();
        this.dialogRef?.close();
      },
      error: (error: unknown) => {
        this.saving.set(false);
        this.lockDialog(false);
        this.errorCode.set(errorCodeOf(error));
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
