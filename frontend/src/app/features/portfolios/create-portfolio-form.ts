import { Component, inject, output, signal } from '@angular/core';
import { FormControl, FormGroup, ReactiveFormsModule, Validators } from '@angular/forms';
import { MatButtonModule } from '@angular/material/button';
import { MatDialogModule, MatDialogRef } from '@angular/material/dialog';
import { MatFormFieldModule } from '@angular/material/form-field';
import { MatInputModule } from '@angular/material/input';
import { MatProgressBarModule } from '@angular/material/progress-bar';
import { TranslocoDirective } from '@jsverse/transloco';
import { errorCodeOf } from '../../core/api/api-error';
import { PortfoliosApi } from '../../core/api/portfolios-api';

// Formulario de alta de cartera, pensado para una ventana emergente que se cierra al crearla
@Component({
  selector: 'app-create-portfolio-form',
  imports: [
    MatButtonModule,
    MatDialogModule,
    MatFormFieldModule,
    MatInputModule,
    MatProgressBarModule,
    ReactiveFormsModule,
    TranslocoDirective,
  ],
  templateUrl: './create-portfolio-form.html',
  styleUrl: '../portfolio-detail/forms.scss',
})
export class CreatePortfolioForm {
  readonly created = output<void>();

  // Solo existe dentro de una ventana emergente; mientras se envía no se puede cerrar
  protected readonly dialogRef = inject(MatDialogRef, { optional: true });
  private readonly api = inject(PortfoliosApi);
  protected readonly saving = signal(false);
  protected readonly errorCode = signal<string | null>(null);

  // Mismas reglas que la API: nombre de 1 a 50 caracteres e importe de 0,01 a 10.000.000 con hasta 2 decimales
  protected readonly form = new FormGroup({
    name: new FormControl('', {
      nonNullable: true,
      validators: [Validators.required, Validators.pattern(/\S/), Validators.maxLength(50)],
    }),
    initialCash: new FormControl<number | null>(null, [
      Validators.required,
      Validators.min(0.01),
      Validators.max(10_000_000),
      Validators.pattern(/^\d+(\.\d{1,2})?$/),
    ]),
  });

  // Crea la cartera una sola vez; si va bien avisa y cierra la ventana, y si no muestra el código de error
  protected create(): void {
    const { name, initialCash } = this.form.getRawValue();
    if (this.form.invalid || initialCash === null || this.saving()) {
      this.form.markAllAsTouched();
      return;
    }
    this.saving.set(true);
    this.lockDialog(true);
    this.errorCode.set(null);
    this.api.create({ name: name.trim(), initialCash }).subscribe({
      next: () => {
        this.created.emit();
        this.dialogRef?.close();
      },
      error: (error: unknown) => {
        this.errorCode.set(errorCodeOf(error));
        this.saving.set(false);
        this.lockDialog(false);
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
