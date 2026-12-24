import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { TestBed } from '@angular/core/testing';
import { beforeEach, describe, expect, it } from 'vitest';
import { AppNotification } from './api.models';
import { NotificationsApi } from './notifications-api';

const notification = (id: number): AppNotification => ({
  id,
  type: 'WELCOME',
  ticker: null,
  portfolioId: null,
  eventDate: null,
  price: null,
  targetPrice: null,
  amount: null,
  purchases: null,
  read: false,
  createdAt: '2026-12-24T10:00:00Z',
});

// Cubre la carga, el contador, el descarte y que al cerrar sesión no quede nada del usuario anterior
describe('NotificationsApi', () => {
  let http: HttpTestingController;
  let api: NotificationsApi;

  beforeEach(() => {
    TestBed.configureTestingModule({ providers: [provideHttpClient(), provideHttpClientTesting()] });
    http = TestBed.inject(HttpTestingController);
    api = TestBed.inject(NotificationsApi);
  });

  const flushUnread = (count: number) => http.expectOne('/api/notifications/unread-count').flush({ count });
  const flushPage = (ids: number[]) =>
    http.expectOne('/api/notifications?page=0').flush({ items: ids.map(notification), page: 0, totalPages: 1 });

  it('loads the list, marks one as read and discards another', () => {
    api.load();
    flushPage([2, 1]);
    flushUnread(2);

    api.markRead(2);
    http.expectOne('/api/notifications/2/read').flush(null);
    flushUnread(1);
    api.remove(1);
    http.expectOne('/api/notifications/1').flush(null);
    flushUnread(0);

    expect(api.items()).toEqual([{ ...notification(2), read: true }]);
    expect(api.unread()).toBe(0);
    http.verify();
  });

  it('ignores a response that arrives after the session is closed', () => {
    api.load();
    api.clear();
    flushPage([1]);
    flushUnread(1);

    expect(api.items()).toEqual([]);
    expect(api.unread()).toBe(0);
  });
});
