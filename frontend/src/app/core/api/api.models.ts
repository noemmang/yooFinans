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
  // Solo en fondos: hora límite de las órdenes (hora de Irlanda), como HH:mm:ss
  orderCutoff?: string | null;
}

// Fila de GET /api/instruments/market; las variaciones son porcentajes y los datos que falten llegan a null
export interface MarketInstrument {
  instrumentId: number;
  ticker: string;
  name: string;
  isin: string;
  instrumentType: 'ETF' | 'FUND';
  trackedIndex: string | null;
  exchangeMic: string;
  issuer: string;
  currency: string;
  lastDate: string | null;
  lastClose: number | null;
  dayChange: number | null;
  monthChange: number | null;
  quarterChange: number | null;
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

// Usuario autenticado tal como lo devuelve GET /api/users/me y PUT /api/users/me/profile (en el registro solo vienen id y correo)
export interface User {
  id: number;
  email: string;
  username?: string | null;
  avatar?: string | null;
}

// Cuerpo de PUT /api/users/me/profile: la foto es una data URL JPEG en base64, o null para quitarla
export interface UpdateProfileRequest {
  username: string;
  avatar: string | null;
}

// Cartera tal como la devuelve /api/portfolios (los importes se muestran como number, los cálculos son del backend)
export interface Portfolio {
  id: number;
  name: string;
  currency: string;
  fees: Fees;
  createdAt: string;
}

// Comisiones de una cartera y cuerpo de PUT /api/portfolios/{id}/fees: fijo en euros y porcentaje (0.25 es el 0,25 %)
export interface Fees {
  buyFixed: number;
  buyPercent: number;
  sellFixed: number;
  sellPercent: number;
}

// Cuerpo de POST /api/portfolios
export interface CreatePortfolioRequest {
  name: string;
}
// Operación tal como la devuelven los endpoints de compra, venta e historial
export interface Transaction {
  id: number;
  instrumentId: number;
  type: 'BUY' | 'SELL' | 'TRANSFER_OUT' | 'TRANSFER_IN';
  requestedAt: string;
  executionDate: string;
  price: number;
  priceSource: string;
  shares: number;
  grossAmount: number;
  fee: number;
  currency: string;
}

// Página del historial: operaciones, número de página (desde 0) y totales
export interface TransactionPage {
  items: Transaction[];
  page: number;
  totalPages: number;
  totalItems: number;
}

// Filtros del historial; sin valor significa todos
export interface TransactionQuery {
  page: number;
  type?: Transaction['type'];
  instrumentId?: number;
}

// Plan periódico de compra; nextDate es la fecha prevista de la siguiente
export interface InvestmentPlan {
  id: number;
  instrumentId: number;
  amount: number;
  frequency: ContributionFrequency;
  startDate: string;
  nextDate: string;
}

// Cuerpo de POST .../plans
export type CreatePlanRequest = Omit<InvestmentPlan, 'id' | 'nextDate'>;

// Posición de una cartera en un instrumento
export interface Holding {
  instrumentId: number;
  shares: number;
}

// Cuerpo de POST .../transactions/buy: sin tradeDate se usa la última sesión guardada
export interface BuyRequest {
  instrumentId: number;
  amount: number;
  tradeDate?: string;
}

// Cuerpo de POST .../transactions/sell
export interface SellRequest {
  instrumentId: number;
  shares?: number;
  percent?: number;
  tradeDate?: string;
}

// Posición valorada dentro del resumen (los porcentajes van de 0 a 100)
export interface PositionSummary {
  instrumentId: number;
  ticker: string;
  name: string;
  shares: number;
  price: number;
  priceDate: string;
  priceSuspect: boolean;
  marketValue: number;
  costBasis: number;
  unrealizedGain: number;
  weightPercent: number;
  costWeightPercent: number;
  returnPercent: number;
}

// Respuesta de GET /api/portfolios/{id}/summary
export interface PortfolioSummary {
  currency: string;
  invested: number;
  withdrawn: number;
  marketValue: number;
  costBasis: number;
  unrealizedGain: number;
  realizedGain: number;
  totalGain: number;
  returnPercent: number;
  gainSharePercent: number;
  feesPaid: number;
  positions: PositionSummary[];
}

// Respuesta de GET /api/portfolios/{id}/evolution
export interface PortfolioEvolution {
  currency: string;
  points: { date: string; invested: number; withdrawn: number; marketValue: number; gain: number }[];
  skippedDates: string[];
}

// Cada cuánto se aporta en una simulación o en un plan
export type ContributionFrequency = 'DAILY' | 'WEEKLY' | 'MONTHLY' | 'QUARTERLY' | 'ANNUAL';

// Alerta de precio; triggeredDate y triggeredPrice son null mientras siga pendiente
export interface PriceAlert {
  id: number;
  instrumentId: number;
  direction: 'ABOVE' | 'BELOW';
  targetPrice: number;
  triggeredDate: string | null;
  triggeredPrice: number | null;
}

// Cuerpo de POST /api/alerts
export type CreateAlertRequest = Pick<PriceAlert, 'instrumentId' | 'direction' | 'targetPrice'>;

export type SimulationType = 'RETIREMENT' | 'COMPOUND' | 'HOME' | 'GOAL';

// Datos de una simulación: solo llega el campo del tipo elegido
export type SimulationRequest = Partial<Record<'retirement' | 'compound' | 'home' | 'goal', object>>;

export type SimulationUnit = 'MONEY' | 'PERCENT' | 'MONTHS' | 'AGE' | 'DATE' | 'YESNO';

// Una tabla y su gráfico; en las series hay un valor por año desde start
export interface SimulationBlock {
  key: string;
  columns: string[];
  rows: { code: string; unit: SimulationUnit; cells: { number: number | null; date: string | null }[] }[];
  axis: 'AGE' | 'YEAR' | 'LOAN_YEAR';
  start: number;
  series: { key: string; values: number[] }[];
}

export interface SimulationResult {
  headline: { value: number; gain: number | null; returnPercent: number | null; months: number | null };
  blocks: SimulationBlock[];
}

// Simulación guardada: sus datos y el resultado calculado hoy
export interface SavedSimulation {
  id: number;
  name: string;
  type: SimulationType;
  input: object;
  result: SimulationResult;
}

// Notificación de la campana; los datos que no apliquen al tipo llegan a null
export interface AppNotification {
  id: number;
  type: 'WELCOME' | 'PRICE_ABOVE' | 'PRICE_BELOW' | 'PLAN_EXECUTED' | 'ORDER_BOUGHT' | 'ORDER_SOLD' | 'ORDER_REJECTED' | 'ORDER_TRANSFERRED' | 'PRICE_CORRECTED' | 'PLAN_SKIPPED' | 'PLAN_FAILED';
  ticker: string | null;
  portfolioId: number | null;
  eventDate: string | null;
  price: number | null;
  targetPrice: number | null;
  // Solo en PRICE_CORRECTED: el cierre que había antes
  previousPrice?: number | null;
  amount: number | null;
  purchases: number | null;
  read: boolean;
  createdAt: string;
}

// Página de GET /api/notifications
export interface NotificationPage {
  items: AppNotification[];
  page: number;
  totalPages: number;
}

// Venta dentro de la estimación fiscal
export interface TaxSale {
  date: string;
  instrumentId: number;
  name: string;
  shares: number;
  proceeds: number;
  cost: number;
  result: number;
  deferredLoss: number;
  recoveredLoss: number;
  computableResult: number;
  provisional: boolean;
}

export interface TaxYear {
  year: number;
  closed: boolean;
  provisionalRules: boolean;
  gains: number;
  losses: number;
  netResult: number;
  appliedPriorLosses: number;
  taxableBase: number;
  estimatedTax: number;
  pendingLosses: number;
  sales: TaxSale[];
}

// Respuesta de GET /api/portfolios/{id}/tax, del ejercicio más reciente al más antiguo
export interface TaxReport {
  currency: string;
  pendingDeferredLoss: number;
  years: TaxYear[];
}

// Orden de un fondo pendiente de valor liquidativo, o rechazada
export interface FundOrder {
  id: number;
  instrumentId: number;
  type: 'BUY' | 'SELL' | 'TRANSFER_OUT';
  // Solo en un traspaso: el fondo de destino
  targetInstrumentId: number | null;
  amount: number | null;
  shares: number | null;
  requestedAt: string;
  valuationDate: string;
  status: 'PENDING' | 'EXECUTED' | 'REJECTED';
  rejectionReason: string | null;
  cancellable: boolean;
}

// Traspaso entre fondos: participaciones o porcentaje del origen; sin fecha queda como orden
export interface TransferRequest {
  fromInstrumentId: number;
  toInstrumentId: number;
  shares?: number;
  percent?: number;
  tradeDate?: string;
}

export interface PriceComparison {
  // Primera y última sesión que comparten; null si no comparten al menos dos
  from: string | null;
  to: string | null;
  series: { instrumentId: number; change: number | null; points: { date: string; change: number }[] }[];
}

// Respuesta de GET /api/portfolios/{id}/evolution/instruments
export interface InstrumentEvolution {
  instrumentId: number;
  ticker: string;
  name: string;
  points: { date: string; gain: number; returnPercent: number }[];
}
