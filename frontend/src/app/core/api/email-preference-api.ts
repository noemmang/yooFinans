import { HttpClient } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { Observable } from 'rxjs';

export interface EmailPreference {
  enabled: boolean;
}

// Cliente HTTP de los avisos por correo
@Injectable({ providedIn: 'root' })
export class EmailPreferenceApi {
  private readonly http = inject(HttpClient);

  get(): Observable<EmailPreference> {
    return this.http.get<EmailPreference>('/api/users/me/email-notifications');
  }

  // El idioma es el de los correos
  update(enabled: boolean, language: string): Observable<EmailPreference> {
    return this.http.put<EmailPreference>('/api/users/me/email-notifications', { enabled, language });
  }
}
