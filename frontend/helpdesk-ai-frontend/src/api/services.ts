import { http } from './http';
import type {
  Adjunto,
  AnalisisIa,
  CambiarEstadoRequest,
  Categoria,
  Comentario,
  CrearTicketRequest,
  CrearUsuarioRequest,
  DashboardResumen,
  LoginRequest,
  LoginResponse,
  Ticket,
  Usuario,
} from './types';

const datos = <T,>(p: Promise<{ data: T }>) => p.then((r) => r.data);

export const authApi = {
  login: (credenciales: LoginRequest) => datos(http.post<LoginResponse>('/auth/login', credenciales)),
};

export const ticketApi = {
  crear: (request: CrearTicketRequest) => datos(http.post<Ticket>('/tickets', request)),
  seguimiento: (codigo: string) => datos(http.get<Ticket>(`/tickets/seguimiento/${codigo}`)),
  listar: () => datos(http.get<Ticket[]>('/tickets')),
  // Filtros resueltos en el backend con una consulta JPQL de parámetros con nombre.
  buscar: (filtros: { estado?: string; prioridad?: string; texto?: string }) =>
    datos(
      http.get<Ticket[]>('/tickets/buscar', {
        params: {
          estado: filtros.estado || undefined,
          prioridad: filtros.prioridad || undefined,
          texto: filtros.texto?.trim() || undefined,
        },
      })
    ),
  obtener: (id: number) => datos(http.get<Ticket>(`/tickets/${id}`)),
  asignarTecnico: (id: number, tecnicoId: number) =>
    datos(http.put<Ticket>(`/tickets/${id}/asignar`, { tecnicoId })),
  tomar: (id: number) => datos(http.put<Ticket>(`/tickets/${id}/tomar`, {})),
  cambiarEstado: (id: number, request: CambiarEstadoRequest) =>
    datos(http.put<Ticket>(`/tickets/${id}/estado`, request)),

  // Chat: staff (JWT)
  listarComentarios: (id: number) => datos(http.get<Comentario[]>(`/tickets/${id}/comentarios`)),
  comentar: (id: number, mensaje: string) =>
    datos(http.post<Comentario>(`/tickets/${id}/comentarios`, { mensaje })),

  // Chat: solicitante (público, vía código de seguimiento)
  listarComentariosPublico: (codigo: string) =>
    datos(http.get<Comentario[]>(`/tickets/seguimiento/${codigo}/comentarios`)),
  comentarPublico: (codigo: string, mensaje: string) =>
    datos(http.post<Comentario>(`/tickets/seguimiento/${codigo}/comentarios`, { mensaje })),

  obtenerAnalisisIa: (id: number) => datos(http.get<AnalisisIa>(`/tickets/${id}/analisis-ia`)),
  reanalizarIa: (id: number) => datos(http.post<AnalisisIa>(`/tickets/${id}/analizar-ia`, {})),
  enviarFeedbackIa: (id: number, feedback: 'ACEPTADO' | 'CORREGIDO') =>
    datos(http.put<AnalisisIa>(`/tickets/${id}/analisis-ia/feedback`, { feedback })),

  calificarSatisfaccion: (codigo: string, calificacion: number, comentario?: string) =>
    datos(http.put<Ticket>(`/tickets/seguimiento/${codigo}/satisfaccion`, { calificacion, comentario })),
};

function formDataCon(archivo: File): FormData {
  const formData = new FormData();
  formData.append('archivo', archivo);
  return formData;
}

export const adjuntoApi = {
  listarPorTicket: (id: number) => datos(http.get<Adjunto[]>(`/tickets/${id}/adjuntos`)),
  subir: (id: number, archivo: File) =>
    datos(http.post<Adjunto>(`/tickets/${id}/adjuntos`, formDataCon(archivo))),
  listarPorCodigo: (codigo: string) =>
    datos(http.get<Adjunto[]>(`/tickets/seguimiento/${codigo}/adjuntos`)),
  subirPorCodigo: (codigo: string, archivo: File) =>
    datos(http.post<Adjunto>(`/tickets/seguimiento/${codigo}/adjuntos`, formDataCon(archivo))),
};

export const categoriaApi = {
  listar: () => datos(http.get<Categoria[]>('/categorias')),
  crear: (nombre: string) => datos(http.post<Categoria>('/categorias', { nombre })),
  actualizar: (id: number, nombre: string) => datos(http.put<Categoria>(`/categorias/${id}`, { nombre })),
  eliminar: (id: number) => http.delete(`/categorias/${id}`).then(() => undefined),
};

export const usuarioApi = {
  listarTecnicos: () => datos(http.get<Usuario[]>('/usuarios/tecnicos')),
  listarTodos: () => datos(http.get<Usuario[]>('/usuarios')),
  crear: (request: CrearUsuarioRequest) => datos(http.post<Usuario>('/usuarios', request)),
  cambiarEstado: (id: number, activo: boolean) =>
    datos(http.put<Usuario>(`/usuarios/${id}/estado`, { activo })),
};

export const dashboardApi = {
  resumen: () => datos(http.get<DashboardResumen>('/dashboard/resumen')),
};
