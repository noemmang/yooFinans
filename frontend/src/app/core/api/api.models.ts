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
