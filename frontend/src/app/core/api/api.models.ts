// Instrumento del catálogo tal como lo devuelve GET /api/instruments
export interface Instrument {
  id: number;
  name: string;
  isin: string;
  ticker: string;
  instrumentType: string;
  trackedIndex: string;
  exchangeMic: string;
  currency: string;
  issuer: string;
  createdAt: string;
}

// Resultado de validar un precio en el backend
export type ValidationStatus = 'VALID' | 'SUSPECT';

// Cierre diario tal como lo devuelve GET /api/instruments/{id}/prices (solo para mostrar, no para calcular)
export interface Price {
  date: string;
  closePrice: number;
  currency: string;
  validationStatus: ValidationStatus;
}

// Cuerpo de error de la API: el frontend traduce el código
export interface ApiError {
  code: string;
}

// Respuesta de POST /api/auth/login y /api/auth/refresh
export interface TokenResponse {
  accessToken: string;
  refreshToken: string;
  tokenType: string;
  expiresInSeconds: number;
}

// Usuario autenticado tal como lo devuelve GET /api/users/me y POST /api/auth/register
export interface User {
  id: number;
  email: string;
}

// Cartera tal como la devuelve /api/portfolios (los importes se muestran como number, los cálculos son del backend)
export interface Portfolio {
  id: number;
  name: string;
  currency: string;
  initialCash: number;
  cashBalance: number;
  createdAt: string;
}

// Cuerpo de POST /api/portfolios
export interface CreatePortfolioRequest {
  name: string;
  initialCash: number;
}