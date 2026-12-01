import { httpResource } from '@angular/common/http';
import { Component, computed } from '@angular/core';
import { RouterLink } from '@angular/router';
import { environment } from '../../../../environments/environment';

/** GET /api/privacidad: lo que cada empresa configura en el backend (variables PRIVACIDAD_*). */
interface DatosPolitica {
  version: string;
  responsable: string;
  ruc: string;
  direccion: string;
  correoContacto: string;
  mesesRetencion: number;
}

/**
 * Política de privacidad (Ley 29733 de Protección de Datos Personales y su reglamento).
 * Los datos del responsable llegan del backend; si la empresa aún no los configuró se muestra
 * "[COMPLETAR]" para que sea evidente antes de publicar el sistema.
 */
@Component({
  selector: 'app-privacidad',
  imports: [RouterLink],
  template: `
    <div class="row justify-content-center">
      <article class="col-lg-9 sh-card p-4 p-md-5">
        <h1 class="h3 fw-bold mb-1">Política de privacidad</h1>
        <p class="text-muted small mb-4">Versión {{ dato('version') }} · Ley N.° 29733, Ley de Protección de Datos Personales</p>

        <h2 class="h6 fw-bold mt-4">1. ¿Quién es responsable de tus datos?</h2>
        <p>
          <strong>{{ dato('responsable') }}</strong> (RUC {{ dato('ruc') }}), con domicilio en {{ dato('direccion') }},
          es el titular del banco de datos personales de solicitudes de soporte y responsable de su tratamiento.
        </p>

        <h2 class="h6 fw-bold mt-4">2. ¿Qué datos recogemos?</h2>
        <p>Al reportar una incidencia: tu nombre, tu correo electrónico, tu celular (opcional), la descripción del
          problema, los mensajes del chat y los archivos que adjuntes.</p>

        <h2 class="h6 fw-bold mt-4">3. ¿Para qué los usamos?</h2>
        <ul>
          <li>Registrar, atender y dar seguimiento a tu solicitud de soporte.</li>
          <li>Enviarte por correo el código de seguimiento y los cambios de estado de tu ticket.</li>
          <li>Generar estadísticas internas del servicio (sin identificarte).</li>
        </ul>
        <p>No usamos tus datos para publicidad ni los vendemos.</p>

        <h2 class="h6 fw-bold mt-4">4. Uso de inteligencia artificial</h2>
        <p>
          El título y la descripción de tu ticket, y los mensajes del chat mientras ningún técnico lo atiende, se envían
          al servicio de IA de Google (Gemini) para clasificar la incidencia y sugerirte pasos iniciales. Tu nombre, correo
          y celular <strong>no</strong> se envían. Evita escribir en la descripción datos sensibles (contraseñas, números de
          tarjeta, datos de salud).
        </p>

        <h2 class="h6 fw-bold mt-4">5. ¿Con quién los compartimos?</h2>
        <p>Solo con el personal técnico que atiende tu caso y con los proveedores necesarios para prestar el servicio
          (alojamiento, correo electrónico e IA), que los tratan por encargo nuestro.</p>

        <h2 class="h6 fw-bold mt-4">6. ¿Cuánto tiempo los conservamos?</h2>
        <p>
          @if (datos(); as d) {
            @if (d.mesesRetencion > 0) {
              Mientras tu ticket esté abierto y hasta {{ d.mesesRetencion }} meses después de cerrado. Luego tu nombre,
              correo y celular se reemplazan automáticamente para que el ticket ya no te identifique.
            } @else {
              [COMPLETAR: plazo de conservación]
            }
          } @else {
            {{ dato('mesesRetencion') }}
          }
        </p>

        <h2 class="h6 fw-bold mt-4">7. Tus derechos (ARCO)</h2>
        <p>
          Puedes pedir el acceso, la rectificación, la cancelación de tus datos u oponerte a su tratamiento escribiendo a
          <strong>{{ dato('correoContacto') }}</strong> con tu código de seguimiento. Responderemos en los plazos que fija
          el reglamento de la Ley 29733. Si no estás conforme con la respuesta, puedes acudir a la Autoridad Nacional de
          Protección de Datos Personales del Ministerio de Justicia y Derechos Humanos.
        </p>

        <h2 class="h6 fw-bold mt-4">8. Seguridad</h2>
        <p class="mb-4">Aplicamos medidas técnicas y organizativas para proteger tus datos: conexión cifrada, acceso
          restringido al personal autorizado y registro de cambios en cada ticket.</p>

        @if (faltanDatos()) {
          <div class="alert alert-warning small mb-4" role="note">
            Esta política tiene datos sin completar. El administrador del sistema debe configurar las variables
            PRIVACIDAD_RESPONSABLE, PRIVACIDAD_RUC, PRIVACIDAD_DIRECCION y PRIVACIDAD_CORREO del backend.
          </div>
        }

        <a routerLink="/crear-ticket" class="btn btn-outline-primary btn-sm"><i class="bi bi-arrow-left me-1"></i>Volver al formulario</a>
      </article>
    </div>
  `,
})
export class Privacidad {
  protected readonly politica = httpResource<DatosPolitica>(() => `${environment.apiUrl}/privacidad`);
  protected readonly datos = computed(() => (this.politica.hasValue() ? this.politica.value() : null));

  protected readonly faltanDatos = computed(() => {
    const d = this.datos();
    return !!d && (!d.responsable || !d.ruc || !d.direccion || !d.correoContacto);
  });

  /** Valor configurado o el marcador [COMPLETAR] (mientras carga: "…"). */
  protected dato(campo: keyof DatosPolitica): string {
    const d = this.datos();
    if (!d) return this.politica.error() ? '[no disponible]' : '…';
    const valor = d[campo];
    return valor === '' || valor === null || valor === undefined ? `[COMPLETAR: ${campo}]` : String(valor);
  }
}
