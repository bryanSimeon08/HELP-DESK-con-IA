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
      texto: 'Cualquier persona de la institución describe su incidencia en menos de un minuto, sin crear una cuenta, y recibe su código de seguimiento también por correo.',
    },
    {
      icono: 'bi-stars',
      titulo: 'La IA clasifica y responde',
      texto: 'Gemini asigna categoría y prioridad al instante, y conversa en el chat del ticket mientras el solicitante espera a que un técnico se asigne.',
    },
    {
      icono: 'bi-person-check',
      titulo: 'El equipo lo resuelve',
      texto: 'El técnico toma el ticket, continúa la conversación donde la IA la dejó, y documenta la solución al cerrarlo.',
    },
  ];

  protected readonly caracteristicas = [
    {
      icono: 'bi-stars',
      titulo: 'IA integrada al flujo, no un chatbot aparte',
      texto: 'La IA clasifica, prioriza y conversa dentro del chat de cada ticket — y se retira automáticamente en cuanto un técnico lo toma.',
    },
    {
      icono: 'bi-chat-dots',
      titulo: 'Chat en vivo por ticket',
      texto: 'El solicitante conversa en tiempo real: primero con la IA y luego con el técnico asignado, todo en el mismo hilo, sin salir de la página de seguimiento.',
    },
    {
      icono: 'bi-lightning-charge',
      titulo: 'Sin fricción para reportar',
      texto: 'El solicitante no necesita cuenta ni contraseña: solo nombre y correo. Recibe su código de seguimiento al instante, también por email.',
    },
    {
      icono: 'bi-kanban',
      titulo: 'Consola real para el equipo técnico',
      texto: 'Bandeja con filtros, asignación de carga, historial de estados y chat en vivo por ticket.',
    },
    {
      icono: 'bi-people',
      titulo: 'Gestión de equipo para administradores',
      texto: 'El administrador crea cuentas de técnicos, ve la carga de trabajo de cada uno y desactiva accesos sin perder el historial.',
    },
    {
      icono: 'bi-bar-chart',
      titulo: 'Indicadores para decidir',
      texto: 'Tiempos de resolución, carga por técnico y efectividad de la IA, en un dashboard para administradores.',
    },
  ];
}
