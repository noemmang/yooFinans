import { Routes } from '@angular/router';
import { authGuard, guestGuard } from './core/auth/auth.guard';

// Rutas: login y registro solo sin sesión, carteras y perfil solo con sesión y precios públicos; todo lo demás va a carteras
export const routes: Routes = [
  { path: '', pathMatch: 'full', redirectTo: 'portfolios' },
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
  {
    path: 'prices',
    loadComponent: () => import('./features/prices/price-evolution').then((m) => m.PriceEvolution),
  },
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
    loadComponent: () => import('./features/simulation/simulation-page').then((m) => m.SimulationPage),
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
  { path: '**', redirectTo: 'portfolios' },
];