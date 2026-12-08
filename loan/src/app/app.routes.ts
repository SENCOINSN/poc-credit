import { inject } from '@angular/core';
import { Routes } from '@angular/router';
import { authGuard } from './core/auth/auth.guard';
import { AuthService } from './core/auth/auth.service';
import { clientCreateGuard, staffGuard } from './core/auth/role.guard';
import { Shell } from './core/layout/shell/shell';

export const routes: Routes = [
  {
    path: '',
    component: Shell,
    canActivate: [authGuard],
    children: [
      {
        path: '',
        pathMatch: 'full',
        redirectTo: () => {
          const auth = inject(AuthService);
          return auth.isClientOnly() ? 'credits' : 'home';
        },
      },
      {
        path: 'home',
        canActivate: [staffGuard],
        loadComponent: () =>
          import('./features/home/home.page').then((m) => m.HomePage),
      },
      {
        path: 'credits',
        loadComponent: () =>
          import('./features/credits/credits.page').then((m) => m.CreditsPage),
      },
      {
        path: 'credits/new',
        canActivate: [clientCreateGuard],
        loadComponent: () =>
          import('./features/credits/new-credit.page').then((m) => m.NewCreditPage),
      },
      {
        path: 'credits/simulator',
        canActivate: [clientCreateGuard],
        loadComponent: () =>
          import('./features/credits/credit-simulator.page').then((m) => m.CreditSimulatorPage),
      },
      {
        path: 'credits/:id',
        loadComponent: () =>
          import('./features/credits/credit-detail.page').then((m) => m.CreditDetailPage),
      },
      {
        path: 'clients',
        canActivate: [staffGuard],
        loadComponent: () =>
          import('./features/clients/clients.page').then((m) => m.ClientsPage),
      },
      {
        path: 'documents',
        canActivate: [staffGuard],
        loadComponent: () =>
          import('./features/documents/documents.page').then((m) => m.DocumentsPage),
      },
      {
        path: 'reports',
        canActivate: [staffGuard],
        loadComponent: () =>
          import('./features/reports/reports.page').then((m) => m.ReportsPage),
      },
      {
        path: 'settings',
        canActivate: [staffGuard],
        loadComponent: () =>
          import('./features/settings/settings.page').then((m) => m.SettingsPage),
      },
    ],
  },
  { path: '**', redirectTo: '' },
];
