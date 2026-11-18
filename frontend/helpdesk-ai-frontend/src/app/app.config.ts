import { provideHttpClient, withInterceptors } from '@angular/common/http';
import { ApplicationConfig, provideBrowserGlobalErrorListeners } from '@angular/core';
import { TitleStrategy, provideRouter, withComponentInputBinding, withInMemoryScrolling } from '@angular/router';
import { routes } from './app.routes';
import { authInterceptor, cargaInterceptor, errorInterceptor } from './core/interceptors/interceptores';
import { TituloPagina } from './core/titulo-pagina';

export const appConfig: ApplicationConfig = {
  providers: [
    provideBrowserGlobalErrorListeners(),
    provideRouter(
      routes,
      // :id, ?codigo=, ?volver=... llegan directo como input() del componente.
      withComponentInputBinding(),
      withInMemoryScrolling({ scrollPositionRestoration: 'top' }),
    ),
    { provide: TitleStrategy, useClass: TituloPagina },
    // Orden: carga → auth (pone el token) → error (reacciona a 401/403).
    provideHttpClient(withInterceptors([cargaInterceptor, authInterceptor, errorInterceptor])),
  ],
};
