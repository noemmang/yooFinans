import { HttpInterceptorFn } from '@angular/common/http';
import { isDevMode } from '@angular/core';

// Dirección pública de la API en producción; debe coincidir con connect-src en staticwebapp.config.json
export const API_ORIGIN = 'https://api.yoofinans.noemmang.com';

// Devuelve la URL real de una petición: en producción las de /api van al backend; en local las resuelve el proxy
export function apiUrl(url: string, devMode: boolean): string {
  return !devMode && url.startsWith('/api/') ? API_ORIGIN + url : url;
}

// Va después del de autenticación, que reconoce la API por la ruta relativa
export const apiBaseUrlInterceptor: HttpInterceptorFn = (request, next) =>
  next(request.clone({ url: apiUrl(request.url, isDevMode()) }));
