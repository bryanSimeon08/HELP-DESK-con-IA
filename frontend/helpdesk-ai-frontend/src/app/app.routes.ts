import { ResolveFn, Routes } from '@angular/router';
import { authGuard, invitadoGuard, rolGuard } from './core/guards/guards';

/** Título dinámico: "Ticket #12" según el :id de la URL. */
const tituloTicket: ResolveFn<string> = (ruta) => `Ticket #${ruta.paramMap.get('id')}`;

// Cada página se carga recién cuando se visita (loadComponent = lazy loading): el bundle
// inicial solo lleva el inicio. El título de cada ruta lo pone TituloPagina ("… · SmartHelp").
export const routes: Routes = [
  {
    path: '',
    title: 'Mesa de ayuda con IA',
    loadComponent: () => import('./features/landing/landing').then((m) => m.Landing),
  },

  // ---------- Solicitante (sin cuenta) ----------
  {
    path: 'crear-ticket',
    title: 'Crear ticket',
    canActivate: [invitadoGuard],
    loadComponent: () => import('./features/publico/crear-ticket/crear-ticket').then((m) => m.CrearTicket),
  },
  {
    path: 'seguimiento',
    title: 'Seguimiento de mi ticket',
    canActivate: [invitadoGuard],
    loadComponent: () => import('./features/publico/seguimiento/seguimiento').then((m) => m.Seguimiento),
  },
  {
    path: 'privacidad',
    title: 'Política de privacidad',
    loadComponent: () => import('./features/publico/privacidad/privacidad').then((m) => m.Privacidad),
  },
  {
    path: 'login',
    title: 'Acceso de personal',
    loadComponent: () => import('./features/auth/login/login').then((m) => m.Login),
  },
  {
    path: 'recuperar-clave',
    title: 'Recuperar contraseña',
    canActivate: [invitadoGuard],
    loadComponent: () => import('./features/auth/recuperar-clave/recuperar-clave').then((m) => m.RecuperarClave),
  },
  {
    path: 'restablecer-clave',
    title: 'Crear contraseña nueva',
    loadComponent: () => import('./features/auth/restablecer-clave/restablecer-clave').then((m) => m.RestablecerClave),
  },

  // ---------- Personal (técnicos y administradores) ----------
  {
    path: 'tickets',
    canActivate: [authGuard],
    children: [
      {
        path: '',
        title: 'Bandeja de tickets',
        loadComponent: () => import('./features/tickets/bandeja/bandeja').then((m) => m.Bandeja),
      },
      {
        path: ':id',
        title: tituloTicket,
        loadComponent: () => import('./features/tickets/detalle-ticket/detalle-ticket').then((m) => m.DetalleTicket),
      },
    ],
  },
  {
    path: 'mi-cuenta',
    title: 'Mi cuenta',
    canActivate: [authGuard],
    loadComponent: () => import('./features/cuenta/mi-cuenta/mi-cuenta').then((m) => m.MiCuenta),
  },

  // ---------- Solo ADMIN: authGuard (¿hay sesión?) y luego rolGuard (¿el rol alcanza?) ----------
  {
    path: '',
    canActivate: [authGuard, rolGuard],
    data: { roles: ['ADMIN'] },
    children: [
      {
        path: 'dashboard',
        title: 'Dashboard',
        loadComponent: () => import('./features/admin/dashboard/dashboard').then((m) => m.Dashboard),
      },
      {
        path: 'equipo',
        title: 'Equipo',
        loadComponent: () => import('./features/admin/equipo/equipo').then((m) => m.Equipo),
      },
      {
        path: 'categorias',
        title: 'Categorías',
        loadComponent: () => import('./features/admin/categorias/categorias').then((m) => m.Categorias),
      },
    ],
  },

  // ---------- Errores ----------
  {
    path: 'prohibido',
    title: 'Acceso denegado',
    loadComponent: () => import('./features/errores/prohibido').then((m) => m.Prohibido),
  },
  {
    path: '**', // siempre al final: cualquier URL que no coincidió arriba
    title: 'Página no encontrada',
    loadComponent: () => import('./features/errores/no-encontrado').then((m) => m.NoEncontrado),
  },
];
