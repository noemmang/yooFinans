import { CurrencyPipe } from '@angular/common';
import { Component, TemplateRef, computed, inject } from '@angular/core';
import { rxResource } from '@angular/core/rxjs-interop';
import { MatButtonModule } from '@angular/material/button';
import { MatCardModule } from '@angular/material/card';
import { MatDialog, MatDialogModule } from '@angular/material/dialog';
import { MatProgressBarModule } from '@angular/material/progress-bar';
import { RouterLink } from '@angular/router';
import { TranslocoDirective } from '@jsverse/transloco';
import { errorCodeOf } from '../../core/api/api-error';
import { PortfoliosApi } from '../../core/api/portfolios-api';
import { LanguageService } from '../../core/i18n/language.service';
import { CreatePortfolioForm } from './create-portfolio-form';

// Pantalla de carteras: lista con su importe de partida y un botón flotante para crear otra
@Component({
  selector: 'app-portfolio-list',
  imports: [
    CreatePortfolioForm,
    CurrencyPipe,
    MatButtonModule,
    MatCardModule,
    MatDialogModule,
    MatProgressBarModule,
    RouterLink,
    TranslocoDirective,
  ],
  templateUrl: './portfolio-list.html',
  styleUrl: './portfolio-list.scss',
})
export class PortfolioList {
  private readonly api = inject(PortfoliosApi);
  private readonly dialog = inject(MatDialog);

  // El idioma activo decide el formato de los importes (1.234,56 € o €1,234.56)
  protected readonly language = inject(LanguageService);
  protected readonly portfolios = rxResource({ stream: () => this.api.list() });

  // Código de error al cargar la lista (o null); el texto lo pone Transloco
  protected readonly loadErrorCode = computed(() => (this.portfolios.error() ? errorCodeOf(this.portfolios.error()) : null));

  protected open(content: TemplateRef<unknown>): void {
    this.dialog.open(content, { width: '720px', maxWidth: '94vw', maxHeight: '96vh' });
  }
}
