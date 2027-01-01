import { NgTemplateOutlet, formatCurrency, formatDate } from '@angular/common';
import { Component, ElementRef, inject, input, signal } from '@angular/core';
import { MatBadgeModule } from '@angular/material/badge';
import { MatButtonModule } from '@angular/material/button';
import { MatDialog } from '@angular/material/dialog';
import { MatProgressBarModule } from '@angular/material/progress-bar';
import { Router } from '@angular/router';
import { TranslocoDirective } from '@jsverse/transloco';
import { InstrumentsApi } from '../../core/api/instruments-api';
import { AppNotification } from '../../core/api/api.models';
import { NotificationsApi } from '../../core/api/notifications-api';
import { LanguageService } from '../../core/i18n/language.service';
import { confirmDelete } from '../confirm-dialog/confirm-dialog';
import { Icon } from '../icon/icon';

// Campana de la barra superior: insignia con los avisos sin leer y panel lateral con la lista
@Component({
  selector: 'app-notification-bell',
  imports: [Icon, MatBadgeModule, MatButtonModule, MatProgressBarModule, NgTemplateOutlet, TranslocoDirective],
  templateUrl: './notification-bell.html',
  styleUrl: './notification-bell.scss',
  host: {
    '[class.in-nav]': "placement() === 'nav'",
    '(document:click)': 'closeIfOutside($event)',
    '(document:keydown.escape)': 'closeOnEscape()',
  },
})
export class NotificationBell {
  protected readonly notifications = inject(NotificationsApi);
  private readonly language = inject(LanguageService);
  private readonly router = inject(Router);
  private readonly host = inject<ElementRef<HTMLElement>>(ElementRef);
  protected readonly open = signal(false);
  // Dónde está el botón: cabecera de escritorio o barra flotante de móvil
  readonly placement = input<'bar' | 'nav'>('bar');
  private readonly instrumentsApi = inject(InstrumentsApi);
  private readonly dialog = inject(MatDialog);
  // El aviso solo guarda las siglas: el id y el nombre salen del catálogo
  private readonly ids = signal(new Map<string, number>());
  private readonly names = signal(new Map<string, string>());

  // Al abrir se recarga, porque el sondeo solo trae el número
  protected toggle(): void {
    this.open.update((open) => !open);
    if (this.open()) {
      this.notifications.load();
      if (!this.names().size) {
        // Si falla se muestran las siglas
        this.instrumentsApi.list().subscribe({
          next: (list) => {
            this.ids.set(new Map(list.map((i) => [i.ticker, i.id])));
            this.names.set(new Map(list.map((i) => [i.ticker, i.name])));
          },
          error: () => undefined,
        });
      }
    }
  }

  // Pulsar un aviso lo marca como leído, cierra el panel y lleva a la pantalla relacionada
  protected select(notification: AppNotification): void {
    if (!notification.read) {
      this.notifications.markRead(notification.id);
    }
    this.open.set(false);
    void this.router.navigateByUrl(this.target(notification));
  }

  // Datos del aviso con el formato del idioma activo, para rellenar su texto
  protected params(n: AppNotification): Record<string, string | number> {
    const lang = this.language.current();
    const money = (value: number | null) => (value === null ? '' : formatCurrency(value, lang, '€', 'EUR', '1.2-6'));
    return {
      name: this.names().get(n.ticker ?? '') ?? n.ticker ?? '',
      price: money(n.price),
      target: money(n.targetPrice),
      previous: money(n.previousPrice ?? null),
      amount: money(n.amount),
      count: n.purchases ?? 0,
      date: n.eventDate ? formatDate(n.eventDate, 'mediumDate', lang) : '',
    };
  }

  // "hace 5 minutos", "ayer"...; a partir de un mes se muestra la fecha
  protected age(createdAt: string): string {
    const lang = this.language.current();
    const seconds = Math.min(0, Math.round((Date.parse(createdAt) - Date.now()) / 1000));
    const format = new Intl.RelativeTimeFormat(lang, { numeric: 'auto' });
    if (seconds > -60) {
      return format.format(0, 'second');
    }
    if (seconds > -3600) {
      return format.format(Math.ceil(seconds / 60), 'minute');
    }
    if (seconds > -86_400) {
      return format.format(Math.ceil(seconds / 3600), 'hour');
    }
    if (seconds > -30 * 86_400) {
      return format.format(Math.ceil(seconds / 86_400), 'day');
    }
    return formatDate(createdAt, 'mediumDate', lang);
  }

  // Se mira la ruta del evento porque el botón pulsado puede haber desaparecido ya del panel
  protected closeIfOutside(event: Event): void {
    const path = event.composedPath();
    // Los clics en la ventana de confirmación no cierran el panel
    const inOverlay = path.some((el) => el instanceof Element && el.matches('.cdk-overlay-container, .cdk-overlay-popover'));
    if (this.open() && !inOverlay && !path.includes(this.host.nativeElement)) {
      this.open.set(false);
    }
  }

  protected remove(n: AppNotification): void {
    confirmDelete(this.dialog, {
      title: 'notifications.removeTitle',
      message: 'notifications.removeMessage',
      confirm: 'notifications.remove',
    }).subscribe(() => this.notifications.remove(n.id));
  }

  protected removeAll(): void {
    confirmDelete(this.dialog, {
      title: 'notifications.removeAllTitle',
      message: 'notifications.removeAllMessage',
      confirm: 'notifications.removeAll',
    }).subscribe(() => this.notifications.removeAll());
  }

  // Con la confirmación abierta, Escape solo la cierra a ella
  protected closeOnEscape(): void {
    if (!this.dialog.openDialogs.length) {
      this.open.set(false);
    }
  }

  private target(notification: AppNotification): string {
    switch (notification.type) {
      case 'PRICE_ABOVE':
      case 'PRICE_BELOW':
      case 'PRICE_CORRECTED':
      {
        const id = this.ids().get(notification.ticker ?? '');
        return id === undefined ? '/market' : `/market/${id}`;
      }
      case 'PLAN_EXECUTED':
      case 'ORDER_BOUGHT':
      case 'ORDER_SOLD':
      case 'ORDER_TRANSFERRED':
      case 'ORDER_REJECTED':
      case 'PLAN_SKIPPED':
      case 'PLAN_FAILED':
        return `/portfolios/${notification.portfolioId}`;
      default:
        return '/market';
    }
  }
}
