import { Component, OnInit } from '@angular/core';
import { RouterLink } from '@angular/router';
import AOS from 'aos';
import { Logo } from '../../shared/logo/logo';

@Component({
  imports: [RouterLink, Logo],
  selector: 'app-landing',
  styleUrl: './landing.scss',
  templateUrl: './landing.html',
})
export class Landing implements OnInit {
  ngOnInit(): void {
    // La ruta se carga de forma lazy, así que AOS necesita re-escanear el DOM
    // una vez que este componente (y sus atributos data-aos) ya existen.
    setTimeout(() => AOS.refreshHard(), 0);
  }

  protected readonly pasos = [
    {
      icono: 'bi-pencil-square',
      titulo: 'Reporta el problema',
      texto: 'Cualquier persona de la institución describe su incidencia en menos de un minuto, sin crear una cuenta.',
    },
    {
      icono: 'bi-stars',
      titulo: 'La IA lo clasifica',
      texto: 'Gemini analiza el texto y asigna categoría, prioridad y un resumen automáticamente — sin intervención manual.',
    },
    {
      icono: 'bi-person-check',
      titulo: 'El equipo lo resuelve',
      texto: 'El técnico recibe el ticket ya priorizado, puede aceptar o corregir la sugerencia, y documenta la solución.',
    },
  ];

  protected readonly caracteristicas = [
    {
      icono: 'bi-stars',
      titulo: 'IA integrada al flujo, no un chatbot',
      texto: 'La inteligencia artificial participa en cada ticket clasificando y priorizando — no es una ventana de chat aparte.',
    },
    {
      icono: 'bi-lightning-charge',
      titulo: 'Sin fricción para reportar',
      texto: 'El solicitante no necesita cuenta ni contraseña: solo nombre y correo, y recibe un código de seguimiento.',
    },
    {
      icono: 'bi-kanban',
      titulo: 'Consola real para el equipo técnico',
      texto: 'Bandeja con filtros, asignación de carga, historial de estados y comentarios por ticket.',
    },
    {
      icono: 'bi-bar-chart',
      titulo: 'Indicadores para decidir',
      texto: 'Tiempos de resolución, carga por técnico y efectividad de la IA, en un dashboard para administradores.',
    },
  ];
}
