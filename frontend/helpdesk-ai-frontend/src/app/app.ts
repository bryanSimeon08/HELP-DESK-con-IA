import { Component, OnInit, inject } from '@angular/core';
import { RouterLink, RouterOutlet } from '@angular/router';
import AOS from 'aos';
import { CargaService } from './core/services/carga.service';
import { Navbar } from './shared/navbar/navbar';

@Component({
  imports: [RouterLink, RouterOutlet, Navbar],
  selector: 'app-root',
  styleUrl: './app.scss',
  templateUrl: './app.html',
})
export class App implements OnInit {
  /** Barra de carga global: visible mientras haya peticiones HTTP en curso (cargaInterceptor). */
  protected readonly carga = inject(CargaService);
  protected readonly anio = new Date().getFullYear();

  ngOnInit(): void {
    AOS.init({ duration: 600, once: true, offset: 60, easing: 'ease-out-cubic' });
  }
}
