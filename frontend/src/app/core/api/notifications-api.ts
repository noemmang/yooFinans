import { HttpClient } from '@angular/common/http';
import { Injectable, inject, signal } from '@angular/core';
import { errorCodeOf } from './api-error';
import { AppNotification, NotificationPage } from './api.models';

const PAGE_SIZE = 20;
const POLL_MS = 60_000;

// Estado compartido de la campana: lista, número sin leer y las acciones contra /api/notifications
@Injectable({ providedIn: 'root' })
export class NotificationsApi {
  private readonly http = inject(HttpClient);
  private readonly itemsState = signal<AppNotification[]>([]);
  private readonly unreadState = signal(0);
  private readonly loadingState = signal(false);
  private readonly moreState = signal(false);
  private readonly errorState = signal<string | null>(null);
  private timer: ReturnType<typeof setInterval> | undefined;
  // Cambia al cerrar sesión, para descartar respuestas que lleguen tarde del usuario anterior
  private session = 0;

  readonly items = this.itemsState.asReadonly();
  readonly unread = this.unreadState.asReadonly();
  readonly loading = this.loadingState.asReadonly();
  readonly hasMore = this.moreState.asReadonly();
  readonly errorCode = this.errorState.asReadonly();

  // Pide el número sin leer ahora y después cada minuto
  start(): void {
    this.stop();
    this.refreshUnread();
    // Con la pestaña oculta no se sondea: cada petición mantendría la API despierta y consumiendo
    this.timer = setInterval(() => document.hidden || this.refreshUnread(), POLL_MS);
  }

  // Al cerrar sesión: para el sondeo y olvida todo
  clear(): void {
    this.stop();
    this.session++;
    this.itemsState.set([]);
    this.unreadState.set(0);
    this.loadingState.set(false);
    this.moreState.set(false);
    this.errorState.set(null);
  }

  // Si falla se deja el número anterior: la insignia no merece un error en pantalla
  refreshUnread(): void {
    const session = this.session;
    this.http.get<{ count: number }>('/api/notifications/unread-count').subscribe({
      next: ({ count }) => session === this.session && this.unreadState.set(count),
      error: () => undefined,
    });
  }

  // Recarga la primera página
  load(): void {
    this.fetch(0);
    this.refreshUnread();
  }

  // La página se calcula con lo que hay en pantalla, así descartar avisos no hace saltar ninguno
  loadMore(): void {
    this.fetch(Math.floor(this.items().length / PAGE_SIZE));
  }

  markRead(id: number): void {
    this.act(this.http.post<void>(`/api/notifications/${id}/read`, null), () =>
      this.itemsState.update((items) => items.map((n) => (n.id === id ? { ...n, read: true } : n))),
    );
  }

  markAllRead(): void {
    this.act(this.http.post<void>('/api/notifications/read-all', null), () =>
      this.itemsState.update((items) => items.map((n) => ({ ...n, read: true }))),
    );
  }

  remove(id: number): void {
    this.act(this.http.delete<void>(`/api/notifications/${id}`), () => {
      this.itemsState.update((items) => items.filter((n) => n.id !== id));
      if (!this.items().length && this.hasMore()) {
        this.fetch(0);
      }
    });
  }

  removeAll(): void {
    this.act(this.http.delete<void>('/api/notifications'), () => {
      this.itemsState.set([]);
      this.moreState.set(false);
    });
  }

  private fetch(page: number): void {
    if (this.loading()) {
      return;
    }
    const session = this.session;
    this.loadingState.set(true);
    this.errorState.set(null);
    this.http.get<NotificationPage>('/api/notifications', { params: { page } }).subscribe({
      next: (result) => {
        if (session !== this.session) {
          return;
        }
        const known = page === 0 ? [] : this.items();
        const ids = new Set(known.map((n) => n.id));
        this.itemsState.set([...known, ...result.items.filter((n) => !ids.has(n.id))]);
        this.moreState.set(result.page + 1 < result.totalPages);
        this.loadingState.set(false);
      },
      error: (error: unknown) => {
        if (session === this.session) {
          this.errorState.set(errorCodeOf(error));
          this.loadingState.set(false);
        }
      },
    });
  }

  // Ejecuta una acción, aplica el cambio en pantalla y vuelve a pedir el número sin leer
  private act(request: ReturnType<HttpClient['post']>, apply: () => void): void {
    const session = this.session;
    this.errorState.set(null);
    request.subscribe({
      next: () => {
        if (session === this.session) {
          apply();
          this.refreshUnread();
        }
      },
      error: (error: unknown) => session === this.session && this.errorState.set(errorCodeOf(error)),
    });
  }

  private stop(): void {
    clearInterval(this.timer);
    this.timer = undefined;
  }
}
