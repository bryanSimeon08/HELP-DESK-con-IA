import { Routes } from '@angular/router';
import { authGuard } from './core/guards/auth-guard';
import { adminGuard } from './core/guards/admin-guard';
import { guestGuard } from './core/guards/guest-guard';

export const routes: Routes = [
  {
    path: '',
    loadComponent: () => import('./features/landing/landing').then((m) => m.Landing),
  },
  {
    path: 'crear-ticket',
    canActivate: [guestGuard],
    loadComponent: () =>
      import('./features/public/crear-ticket/crear-ticket').then((m) => m.CrearTicket),
  },
  {
    path: 'seguimiento',
    canActivate: [guestGuard],
    loadComponent: () =>
      import('./features/public/seguimiento/seguimiento').then((m) => m.Seguimiento),
  },
  {
    path: 'login',
    loadComponent: () => import('./features/auth/login/login').then((m) => m.Login),
  },
  {
    path: 'tickets',
    canActivate: [authGuard],
    loadComponent: () => import('./features/tickets/bandeja/bandeja').then((m) => m.Bandeja),
  },
  {
    path: 'tickets/:id',
    canActivate: [authGuard],
    loadComponent: () =>
      import('./features/tickets/detalle-ticket/detalle-ticket').then((m) => m.DetalleTicket),
  },
  {
    path: 'dashboard',
    canActivate: [adminGuard],
    loadComponent: () => import('./features/dashboard/dashboard').then((m) => m.Dashboard),
  },
  {
    path: 'equipo',
    canActivate: [adminGuard],
    loadComponent: () => import('./features/equipo/equipo').then((m) => m.Equipo),
  },
  { path: '**', redirectTo: '' },
];
