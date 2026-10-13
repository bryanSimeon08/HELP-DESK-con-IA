import { useEffect } from 'react';
import { Link } from 'react-router-dom';
import AOS from 'aos';
import { Logo } from '../components/Logo';

const PASOS = [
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

const CARACTERISTICAS = [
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

export default function Landing() {
  useEffect(() => {
    // AOS necesita re-escanear el DOM una vez que existen los atributos data-aos.
    const t = setTimeout(() => AOS.refreshHard(), 0);
    return () => clearTimeout(t);
  }, []);

  return (
    <>
      {/* Hero */}
      <section className="sh-gradient rounded-top-4 text-white pt-5 px-4 px-md-5 sh-hero-landing">
        <div className="row align-items-start g-4">
          <div className="col-lg-8">
            <span className="badge bg-white text-primary-dark bg-opacity-75 mb-3 fw-semibold px-3 py-2">
              <i className="bi bi-stars me-1"></i>Gestión de incidencias con IA
            </span>
            <h1 className="sh-hero-title fw-bold mb-3">
              El soporte técnico de tu institución, organizado por inteligencia artificial
            </h1>
            <p className="fs-5 opacity-90 mb-4 col-lg-10">
              SmartHelp centraliza cada solicitud, la clasifica automáticamente y le da al equipo técnico las
              herramientas para resolver más rápido — sin WhatsApp, sin correos perdidos, sin hojas de cálculo.
            </p>
            <div className="d-flex flex-wrap gap-2">
              <Link to="/crear-ticket" className="btn btn-light btn-lg fw-semibold text-primary-dark">
                <i className="bi bi-plus-circle me-1"></i>Reportar una incidencia
              </Link>
              <Link to="/login" className="btn btn-outline-light btn-lg">
                <i className="bi bi-shield-lock me-1"></i>Soy personal técnico
              </Link>
            </div>
          </div>
        </div>
      </section>

      {/* Mockup flotante: se asoma fuera del hero, como una ventana de la app real */}
      <div className="sh-floating-window mx-auto">
        <div className="sh-window-bar">
          <span className="sh-window-dot" style={{ background: '#ff5f56' }}></span>
          <span className="sh-window-dot" style={{ background: '#ffbd2e' }}></span>
          <span className="sh-window-dot" style={{ background: '#27c93f' }}></span>
          <span className="sh-window-url">smarthelp.app/tickets/9</span>
        </div>
        <div className="sh-window-body row g-0">
          <div className="col-12 col-md-8 p-3 border-end">
            <div className="d-flex justify-content-between align-items-start mb-2 gap-2">
              <div>
                <div className="fw-bold">Toda la sede sin internet</div>
                <div className="small text-muted d-none d-sm-block">
                  Ninguna sucursal tiene conexión, nadie puede trabajar con normalidad...
                </div>
              </div>
              <span className="sh-mock-badge sh-mock-badge-critica flex-shrink-0">CRÍTICA</span>
            </div>
            <div className="d-flex flex-wrap gap-2 mt-3">
              <span className="sh-chip"><i className="bi bi-tag"></i>Redes</span>
              <span className="sh-chip"><i className="bi bi-person-gear"></i>Juan Pérez</span>
            </div>
          </div>
          <div className="col-12 col-md-4 p-3 sh-window-side">
            <div className="d-flex align-items-center gap-2 mb-2">
              <i className="bi bi-stars text-primary"></i>
              <span className="fw-semibold small">Sugerencia IA</span>
            </div>
            <div className="small text-muted mb-2">Redes · Crítica</div>
            <div className="progress" style={{ height: 5 }}>
              <div className="progress-bar bg-primary" style={{ width: '99%' }}></div>
            </div>
            <div className="small text-muted mt-1">99% confianza</div>
          </div>
        </div>
      </div>

      <div className="sh-hero-spacer"></div>

      {/* Cómo funciona */}
      <section className="mb-5">
        <h2 className="text-center fw-bold mb-2" data-aos="fade-up">Cómo funciona</h2>
        <p className="text-center text-muted mb-4" data-aos="fade-up">De la incidencia a la solución, en tres pasos.</p>
        <div className="row g-4">
          {PASOS.map((paso, i) => (
            <div key={paso.titulo} className="col-md-4" data-aos="fade-up" data-aos-delay={i * 120}>
              <div className="sh-card sh-card-hover p-4 h-100 text-center sh-step-card">
                <div className="sh-icon-badge mx-auto mb-3">
                  <i className={`bi ${paso.icono}`}></i>
                </div>
                <div className="sh-step-number">{i + 1}</div>
                <h5 className="fw-bold">{paso.titulo}</h5>
                <p className="text-muted small mb-0">{paso.texto}</p>
              </div>
            </div>
          ))}
        </div>
      </section>

      {/* Características */}
      <section className="mb-5">
        <h2 className="text-center fw-bold mb-2" data-aos="fade-up">Por qué SmartHelp no es "otro chatbot"</h2>
        <p className="text-center text-muted mb-4" data-aos="fade-up">
          La IA está integrada en el flujo de gestión, no es una funcionalidad aparte.
        </p>
        <div className="row g-4">
          {CARACTERISTICAS.map((c, i) => (
            <div key={c.titulo} className="col-md-6" data-aos="fade-up" data-aos-delay={i * 90}>
              <div className="d-flex gap-3">
                <div className="sh-icon-badge flex-shrink-0">
                  <i className={`bi ${c.icono}`}></i>
                </div>
                <div>
                  <h6 className="fw-bold mb-1">{c.titulo}</h6>
                  <p className="text-muted small mb-0">{c.texto}</p>
                </div>
              </div>
            </div>
          ))}
        </div>
      </section>

      {/* CTA final */}
      <section className="sh-card sh-cta-final p-5 text-center mb-4" data-aos="zoom-in">
        <Logo height={40} className="mb-3" />
        <h3 className="fw-bold mb-2">¿Tienes un problema técnico ahora mismo?</h3>
        <p className="text-muted mb-4">Repórtalo en menos de un minuto, sin crear una cuenta.</p>
        <Link to="/crear-ticket" className="btn btn-primary btn-lg px-4">
          <i className="bi bi-plus-circle me-1"></i>Crear ticket
        </Link>
      </section>
    </>
  );
}
