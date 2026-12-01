export type Rol = 'ADMIN' | 'TECNICO';

/** UsuarioResponse de la API (equipo y "Mi cuenta"). */
export interface Usuario {
  id: number;
  nombre: string;
  email: string;
  rol: Rol;
  activo: boolean;
  ticketsActivos: number;
  /** Bloqueada ahora mismo por intentos fallidos de inicio de sesión. */
  bloqueado: boolean;
}

export interface CrearUsuarioRequest {
  nombre: string;
  email: string;
  password: string;
  confirmarPassword: string;
  rol: Rol;
}

/** PUT /api/usuarios/{id} (la contraseña se cambia aparte). */
export interface EditarUsuarioRequest {
  nombre: string;
  email: string;
  rol: Rol;
}

/** PUT /api/usuarios/{id}/clave: el administrador fija una contraseña nueva. */
export interface FijarClaveRequest {
  claveNueva: string;
  confirmarClave: string;
}

/** PUT /api/perfil/clave: el usuario cambia la suya. */
export interface CambiarClaveRequest extends FijarClaveRequest {
  claveActual: string;
}

export interface Categoria {
  id: number;
  nombre: string;
}

export interface Conteo {
  etiqueta: string;
  cantidad: number;
}

export interface DashboardResumen {
  totalTickets: number;
  ticketsAbiertos: number;
  ticketsResueltos: number;
  ticketsSinAsignar: number;
  ticketsVencidos: number;
  tiempoPromedioResolucionHoras: number;
  calificacionSatisfaccionPromedio: number | null;
  totalCalificaciones: number;
  porEstado: Conteo[];
  porPrioridad: Conteo[];
  porCategoria: Conteo[];
  cargaPorTecnico: Conteo[];
  iaAceptados: number;
  iaCorregidos: number;
  iaPendientes: number;
  iaPorcentajeEfectividad: number;
}
