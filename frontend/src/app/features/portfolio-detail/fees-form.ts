import { Component, OnInit, inject, input, output, signal } from '@angular/core';
import { FormControl, FormGroup, ReactiveFormsModule, Validators } from '@angular/forms';
import { MatButtonModule } from '@angular/material/button';
import { MatCardModule } from '@angular/material/card';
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
  imports: [MatButtonModule, MatCardModule, MatFormFieldModule, MatInputModule, ReactiveFormsModule, TranslocoDirective],
  templateUrl: './fees-form.html',
  styleUrl: './forms.scss',
})
export class FeesForm implements OnInit {
  readonly portfolio = input.required<Portfolio>();
  readonly updated = output<void>();

  private readonly api = inject(PortfoliosApi);
  protected readonly saving = signal(false);
  protected readonly saved = signal(false);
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

  protected save(): void {
    const { buyFixed, buyPercent, sellFixed, sellPercent } = this.form.getRawValue();
    if (this.saving() || this.form.invalid) {
      this.form.markAllAsTouched();
      return;
    }
    this.saving.set(true);
    this.saved.set(false);
    this.errorCode.set(null);
    const fees = { buyFixed: buyFixed!, buyPercent: buyPercent!, sellFixed: sellFixed!, sellPercent: sellPercent! };
    this.api.updateFees(this.portfolio().id, fees).subscribe({
      next: () => {
        this.saving.set(false);
        this.saved.set(true);
        this.updated.emit();
      },
      error: (error: unknown) => {
        this.saving.set(false);
        this.errorCode.set(errorCodeOf(error));
      },
    });
  }
}
