import { Component, OnInit, inject, input, signal } from '@angular/core';
import { MatButtonModule } from '@angular/material/button';
import { MatDialogModule, MatDialogRef } from '@angular/material/dialog';
import { MatFormFieldModule } from '@angular/material/form-field';
import { MatProgressBarModule } from '@angular/material/progress-bar';
import { MatSelectModule } from '@angular/material/select';
import { TranslocoDirective } from '@jsverse/transloco';
import { errorCodeOf } from '../../core/api/api-error';
import { Instrument, Portfolio } from '../../core/api/api.models';
import { PortfolioReport } from './portfolio-report';

// Ventana del informe: se elige el año, desde el de la primera operación hasta el actual
@Component({
  selector: 'app-report-form',
  imports: [
    MatButtonModule,
    MatDialogModule,
    MatFormFieldModule,
    MatProgressBarModule,
    MatSelectModule,
    TranslocoDirective,
  ],
  templateUrl: './report-form.html',
  styleUrl: './forms.scss',
})
export class ReportForm implements OnInit {
  readonly portfolio = input.required<Portfolio>();
  readonly instruments = input.required<Instrument[]>();

  private readonly report = inject(PortfolioReport);
  protected readonly dialogRef = inject(MatDialogRef, { optional: true });

  private readonly currentYear = new Date().getFullYear();
  // El año actual viene elegido; los anteriores se añaden al conocer la primera operación
  protected readonly year = signal(this.currentYear);
  protected readonly years = signal([this.currentYear]);
  protected readonly busy = signal(true);
  protected readonly errorCode = signal<string | null>(null);

  async ngOnInit(): Promise<void> {
    await this.run(async () => {
      const first = Math.min((await this.report.firstYear(this.portfolio().id)) ?? this.currentYear, this.currentYear);
      this.years.set(Array.from({ length: this.currentYear - first + 1 }, (_, i) => this.currentYear - i));
    });
  }

  protected async download(): Promise<void> {
    if (!this.busy()) {
      await this.run(() => this.report.download(this.portfolio(), this.instruments(), this.year()));
    }
  }

  // Marca la ventana como ocupada mientras dura la tarea y guarda su error
  private async run(task: () => Promise<void>): Promise<void> {
    this.busy.set(true);
    this.errorCode.set(null);
    try {
      await task();
    } catch (error) {
      this.errorCode.set(errorCodeOf(error));
    } finally {
      this.busy.set(false);
    }
  }
}
