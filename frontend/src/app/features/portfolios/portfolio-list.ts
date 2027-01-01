import { Component, TemplateRef, computed, inject, signal } from '@angular/core';
import { rxResource } from '@angular/core/rxjs-interop';
import { MatDialog, MatDialogModule } from '@angular/material/dialog';
import { MatProgressBarModule } from '@angular/material/progress-bar';
import { TranslocoDirective } from '@jsverse/transloco';
import { errorCodeOf } from '../../core/api/api-error';
import { Portfolio } from '../../core/api/api.models';
import { NotificationsApi } from '../../core/api/notifications-api';
import { PortfoliosApi } from '../../core/api/portfolios-api';
import { confirmDelete } from '../../shared/confirm-dialog/confirm-dialog';
import { CreatePortfolioForm } from './create-portfolio-form';
import { PortfolioCard } from './portfolio-card';
import { RenamePortfolioForm } from './rename-portfolio-form';
import { Icon } from '../../shared/icon/icon';

// Pantalla de carteras: una tarjeta por cartera y otra con «+» para crear; borrar pide confirmación
@Component({
  selector: 'app-portfolio-list',
  imports: [Icon, CreatePortfolioForm, MatDialogModule, MatProgressBarModule, PortfolioCard, RenamePortfolioForm, TranslocoDirective],
  templateUrl: './portfolio-list.html',
  styleUrls: ['../../shared/card-grid.scss', './portfolio-list.scss'],
})
export class PortfolioList {
  private readonly api = inject(PortfoliosApi);
  private readonly dialog = inject(MatDialog);
  private readonly notifications = inject(NotificationsApi);

  protected readonly portfolios = rxResource({ stream: () => this.api.list() });
  private readonly deleteError = signal<string | null>(null);

  // Código de error al cargar o borrar (o null); el texto lo pone Transloco
  protected readonly errorCode = computed(() =>
    this.portfolios.error() ? errorCodeOf(this.portfolios.error()) : this.deleteError(),
  );

  // Abre una ventana; la cartera, si se da, llega a la plantilla
  protected open(content: TemplateRef<unknown>, portfolio?: Portfolio): void {
    this.dialog.open(content, { width: '720px', maxWidth: '94vw', maxHeight: '96vh', data: portfolio });
  }

  protected delete(portfolio: Portfolio): void {
    confirmDelete(this.dialog, {
      title: 'portfolios.delete.title',
      message: 'portfolios.delete.message',
      confirm: 'portfolios.delete.confirm',
      params: { name: portfolio.name },
    }).subscribe(() => {
      this.deleteError.set(null);
      this.api.delete(portfolio.id).subscribe({
        next: () => {
          this.portfolios.reload();
          // Sus avisos se borran con ella
          this.notifications.refreshUnread();
        },
        error: (error: unknown) => {
          this.deleteError.set(errorCodeOf(error));
          this.portfolios.reload();
        },
      });
    });
  }
}
