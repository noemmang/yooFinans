import { CurrencyPipe } from '@angular/common';
import { Component, computed, inject, signal, viewChild } from '@angular/core';
import { rxResource } from '@angular/core/rxjs-interop';
import { FormControl, FormGroup, FormGroupDirective, ReactiveFormsModule, Validators } from '@angular/forms';
import { MatButtonModule } from '@angular/material/button';
import { MatCardModule } from '@angular/material/card';
import { MatFormFieldModule } from '@angular/material/form-field';
import { MatInputModule } from '@angular/material/input';
import { MatProgressBarModule } from '@angular/material/progress-bar';
import { RouterLink } from '@angular/router';
import { TranslocoDirective } from '@jsverse/transloco';
import { errorCodeOf } from '../../core/api/api-error';
import { PortfoliosApi } from '../../core/api/portfolios-api';
import { LanguageService } from '../../core/i18n/language.service';

// Pantalla de carteras: formulario de alta y lista de las carteras del usuario con su saldo
@Component({
  selector: 'app-portfolio-list',
  imports: [
    CurrencyPipe,
    MatButtonModule,
    MatCardModule,
    MatFormFieldModule,
    MatInputModule,
    MatProgressBarModule,
    ReactiveFormsModule,
    RouterLink,
    TranslocoDirective,
  ],
  templateUrl: './portfolio-list.html',
  styleUrl: './portfolio-list.scss',
})
export class PortfolioList {
  private readonly api = inject(PortfoliosApi);
  private readonly formDirective = viewChild.required(FormGroupDirective);

  // El idioma activo decide el formato de los importes (1.234,56 € o €1,234.56)
  protected readonly language = inject(LanguageService);
  protected readonly portfolios = rxResource({ stream: () => this.api.list() });
  protected readonly saving = signal(false);
  protected readonly createErrorCode = signal<string | null>(null);

  // Código de error al cargar la lista (o null); el texto lo pone Transloco
  protected readonly loadErrorCode = computed(() => (this.portfolios.error() ? errorCodeOf(this.portfolios.error()) : null));

  // Mismas reglas que la API: nombre de 1 a 50 caracteres y saldo de 0,01 a 10.000.000 con hasta 2 decimales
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

  // Crea la cartera con los datos del formulario; si va bien vacía el formulario y recarga la lista, y si no muestra el código de error
  protected create(): void {
    const { name, initialCash } = this.form.getRawValue();
    if (this.form.invalid || initialCash === null || this.saving()) {
      this.form.markAllAsTouched();
      return;
    }
    this.saving.set(true);
    this.createErrorCode.set(null);
    this.api.create({ name: name.trim(), initialCash }).subscribe({
      next: () => {
        // resetForm también limpia el estado de enviado, para que no salgan errores en los campos vacíos
        this.formDirective().resetForm();
        this.saving.set(false);
        this.portfolios.reload();
      },
      error: (error: unknown) => {
        this.createErrorCode.set(errorCodeOf(error));
        this.saving.set(false);
      },
    });
  }
}