import { formatCurrency, formatDate } from '@angular/common';
import { Component, ElementRef, inject, signal } from '@angular/core';
import { MatBadgeModule } from '@angular/material/badge';
import { MatButtonModule } from '@angular/material/button';
import { MatProgressBarModule } from '@angular/material/progress-bar';
import { Router } from '@angular/router';
import { TranslocoDirective } from '@jsverse/transloco';
import { AppNotification } from '../../core/api/api.models';
import { NotificationsApi } from '../../core/api/notifications-api';
import { LanguageService } from '../../core/i18n/language.service';

// Campana de la barra superior: insignia con los avisos sin leer y panel lateral con la lista
@Component({
  selector: 'app-notification-bell',
  imports: [MatBadgeModule, MatButtonModule, MatProgressBarModule, TranslocoDirective],
  templateUrl: './notification-bell.html',
  styleUrl: './notification-bell.scss',
  host: {
    '(document:click)': 'closeIfOutside($event)',
    '(document:keydown.escape)': 'open.set(false)',
  },
})
export class NotificationBell {
  protected readonly notifications = inject(NotificationsApi);
  private readonly language = inject(LanguageService);
  private readonly router = inject(Router);
  private readonly host = inject<ElementRef<HTMLElement>>(ElementRef);
  protected readonly open = signal(false);

  // Al abrir se recarga, porque el sondeo solo trae el número
  protected toggle(): void {
    this.open.update((open) => !open);
    if (this.open()) {
      this.notifications.load();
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
      ticker: n.ticker ?? '',
      price: money(n.price),
      target: money(n.targetPrice),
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
    if (this.open() && !event.composedPath().includes(this.host.nativeElement)) {
      this.open.set(false);
    }
  }

  private target(notification: AppNotification): string {
    switch (notification.type) {
      case 'PRICE_ABOVE':
      case 'PRICE_BELOW':
        return '/alerts';
      case 'PLAN_EXECUTED':
        return `/portfolios/${notification.portfolioId}`;
      default:
        return '/portfolios';
    }
  }
}
