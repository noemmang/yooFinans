import { Routes } from '@angular/router';
import { authGuard, guestGuard } from './core/auth/auth.guard';

// Rutas: mercado público y pantalla de entrada; login y registro solo sin sesión y el resto solo con sesión
export const routes: Routes = [
  { path: '', pathMatch: 'full', redirectTo: 'market' },
  {
    path: 'login',
    canActivate: [guestGuard],
    data: { mode: 'login' },
    loadComponent: () => import('./features/auth/auth-page').then((m) => m.AuthPage),
  },
  {
    path: 'register',
    canActivate: [guestGuard],
    data: { mode: 'register' },
    loadComponent: () => import('./features/auth/auth-page').then((m) => m.AuthPage),
  },
  // Sin guarda: el enlace del correo debe abrirse haya o no sesión
  {
    path: 'reset-password',
    loadComponent: () => import('./features/auth/reset-password-page').then((m) => m.ResetPasswordPage),
  },
  {
    path: 'market',
    loadComponent: () => import('./features/market/market-list').then((m) => m.MarketList),
  },
  {
    path: 'market/compare',
    loadComponent: () => import('./features/market/compare-page').then((m) => m.ComparePage),
  },
  {
    path: 'market/:id',
    loadComponent: () => import('./features/market/instrument-detail').then((m) => m.InstrumentDetail),
  },
  // Dirección antigua de la pantalla de precios
  { path: 'prices', redirectTo: 'market' },
  {
    path: 'portfolios',
    canActivate: [authGuard],
    loadComponent: () => import('./features/portfolios/portfolio-list').then((m) => m.PortfolioList),
  },
  {
    path: 'portfolios/:id',
    canActivate: [authGuard],
    loadComponent: () => import('./features/portfolio-detail/portfolio-detail').then((m) => m.PortfolioDetail),
  },
  {
    path: 'simulation',
    canActivate: [authGuard],
    loadComponent: () => import('./features/simulation/simulation-list').then((m) => m.SimulationList),
  },
  {
    path: 'simulation/new',
    canActivate: [authGuard],
    loadComponent: () => import('./features/simulation/simulation-detail').then((m) => m.SimulationDetail),
  },
  {
    path: 'simulation/:id',
    canActivate: [authGuard],
    loadComponent: () => import('./features/simulation/simulation-detail').then((m) => m.SimulationDetail),
  },
  {
    path: 'alerts',
    canActivate: [authGuard],
    loadComponent: () => import('./features/alerts/alerts-page').then((m) => m.AlertsPage),
  },
  {
    path: 'profile',
    canActivate: [authGuard],
    loadComponent: () => import('./features/profile/profile-page').then((m) => m.ProfilePage),
  },
  // Sin guarda: sin sesión también se puede cambiar el idioma
  {
    path: 'settings',
    loadComponent: () => import('./features/settings/settings-page').then((m) => m.SettingsPage),
  },
  { path: '**', redirectTo: 'market' },
];