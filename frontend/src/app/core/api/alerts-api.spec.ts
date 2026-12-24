import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { TestBed } from '@angular/core/testing';
import { describe, expect, it } from 'vitest';
import { AlertsApi } from './alerts-api';

// Cubre el contador de avisos sin ver
describe('AlertsApi', () => {
  it('keeps the unseen count and clears it after marking them as seen', () => {
    TestBed.configureTestingModule({ providers: [provideHttpClient(), provideHttpClientTesting()] });
    const http = TestBed.inject(HttpTestingController);
    const api = TestBed.inject(AlertsApi);

    api.refreshUnseen();
    http.expectOne('/api/alerts/unseen-count').flush({ count: 2 });
    expect(api.unseen()).toBe(2);

    api.markSeen();
    const request = http.expectOne('/api/alerts/seen');
    expect(request.request.method).toBe('POST');
    request.flush(null);
    expect(api.unseen()).toBe(0);
    http.verify();
  });
});
