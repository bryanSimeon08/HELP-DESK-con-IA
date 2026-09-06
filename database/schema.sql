-- =========================================================
-- HelpDesk AI - Schema de base de datos (PostgreSQL / Supabase)
-- Ejecutar completo en: Supabase Dashboard > SQL Editor > New query
-- =========================================================

-- Extensión necesaria para generar UUIDs (gen_random_uuid)
create extension if not exists pgcrypto;

-- ---------------------------------------------------------
-- usuarios: personal técnico / administrativo (login JWT)
-- ---------------------------------------------------------
create table usuarios (
    id bigserial primary key,
    nombre varchar(120) not null,
    email varchar(150) not null unique,
    password_hash varchar(255) not null,
    rol varchar(20) not null check (rol in ('ADMIN', 'TECNICO')),
    activo boolean not null default true,
    fecha_creacion timestamptz not null default now()
);

-- ---------------------------------------------------------
-- solicitantes: usuarios externos que crean tickets sin cuenta
-- ---------------------------------------------------------
create table solicitantes (
    id bigserial primary key,
    nombre varchar(120) not null,
    email varchar(150) not null,
    telefono varchar(20),
    fecha_creacion timestamptz not null default now()
);

create index idx_solicitantes_email on solicitantes(email);

-- ---------------------------------------------------------
-- categorias
-- ---------------------------------------------------------
create table categorias (
    id bigserial primary key,
    nombre varchar(80) not null unique
);

-- ---------------------------------------------------------
-- tickets
-- ---------------------------------------------------------
create table tickets (
    id bigserial primary key,
    titulo varchar(150) not null,
    descripcion text not null,
    categoria_id bigint references categorias(id),
    prioridad varchar(20) not null default 'MEDIA'
        check (prioridad in ('BAJA', 'MEDIA', 'ALTA', 'CRITICA')),
    estado varchar(20) not null default 'NUEVO'
        check (estado in ('NUEVO', 'EN_PROGRESO', 'RESUELTO', 'CERRADO')),
    creado_por_solicitante_id bigint references solicitantes(id),
    asignado_a bigint references usuarios(id),
    codigo_seguimiento uuid not null unique default gen_random_uuid(),
    fecha_creacion timestamptz not null default now(),
    fecha_actualizacion timestamptz not null default now(),
    sla_vencimiento timestamptz,
    calificacion_satisfaccion integer
        check (calificacion_satisfaccion is null or calificacion_satisfaccion between 1 and 5),
    comentario_satisfaccion text
);

create index idx_tickets_estado on tickets(estado);
create index idx_tickets_prioridad on tickets(prioridad);
create index idx_tickets_asignado_a on tickets(asignado_a);
create index idx_tickets_categoria_id on tickets(categoria_id);
create index idx_tickets_codigo_seguimiento on tickets(codigo_seguimiento);

-- ---------------------------------------------------------
-- comentarios
-- ---------------------------------------------------------
create table comentarios (
    id bigserial primary key,
    ticket_id bigint not null references tickets(id) on delete cascade,
    autor_tipo varchar(20) not null check (autor_tipo in ('SOLICITANTE', 'TECNICO', 'IA')),
    autor_id bigint, -- null cuando autor_tipo = 'IA'
    mensaje text not null,
    fecha timestamptz not null default now()
);

create index idx_comentarios_ticket_id on comentarios(ticket_id);

-- ---------------------------------------------------------
-- adjuntos
-- ---------------------------------------------------------
create table adjuntos (
    id bigserial primary key,
    ticket_id bigint not null references tickets(id) on delete cascade,
    url_storage varchar(255) not null,
    nombre_archivo varchar(150) not null,
    fecha_subida timestamptz not null default now()
);

create index idx_adjuntos_ticket_id on adjuntos(ticket_id);

-- ---------------------------------------------------------
-- historial_estados
-- ---------------------------------------------------------
create table historial_estados (
    id bigserial primary key,
    ticket_id bigint not null references tickets(id) on delete cascade,
    estado_anterior varchar(20),
    estado_nuevo varchar(20) not null,
    usuario_id bigint references usuarios(id),
    fecha timestamptz not null default now()
);

create index idx_historial_ticket_id on historial_estados(ticket_id);

-- ---------------------------------------------------------
-- analisis_ia: salida estructurada de la IA (no es un chat)
-- ---------------------------------------------------------
create table analisis_ia (
    id bigserial primary key,
    ticket_id bigint not null unique references tickets(id) on delete cascade,
    categoria_sugerida varchar(80),
    prioridad_sugerida varchar(20)
        check (prioridad_sugerida in ('BAJA', 'MEDIA', 'ALTA', 'CRITICA')),
    resumen text,
    confianza decimal(5,2),
    feedback_tecnico varchar(20) not null default 'PENDIENTE'
        check (feedback_tecnico in ('ACEPTADO', 'CORREGIDO', 'PENDIENTE')),
    fecha_analisis timestamptz not null default now()
);

-- ---------------------------------------------------------
-- articulos_kb: base de conocimiento
-- ---------------------------------------------------------
create table articulos_kb (
    id bigserial primary key,
    titulo varchar(150) not null,
    contenido text not null,
    categoria_id bigint references categorias(id),
    tags varchar(255),
    fecha_creacion timestamptz not null default now()
);

create index idx_articulos_kb_categoria_id on articulos_kb(categoria_id);

-- ---------------------------------------------------------
-- sla_config
-- ---------------------------------------------------------
create table sla_config (
    id bigserial primary key,
    categoria_id bigint references categorias(id),
    prioridad varchar(20) not null
        check (prioridad in ('BAJA', 'MEDIA', 'ALTA', 'CRITICA')),
    tiempo_respuesta_horas integer not null,
    tiempo_resolucion_horas integer not null,
    unique (categoria_id, prioridad)
);

-- Valores por defecto (categoria_id = null → aplica a cualquier categoría).
-- Si se agrega una fila específica por categoría, esa tiene prioridad sobre esta.
insert into sla_config (categoria_id, prioridad, tiempo_respuesta_horas, tiempo_resolucion_horas) values
    (null, 'CRITICA', 1, 4),
    (null, 'ALTA', 2, 8),
    (null, 'MEDIA', 4, 24),
    (null, 'BAJA', 8, 72);

-- =========================================================
-- Seguridad: Row Level Security activado en todas las tablas.
-- Sin políticas propias: Supabase (anon/authenticated vía PostgREST)
-- no podrá leer/escribir nada. El único acceso es el backend
-- Spring Boot, que se conecta directo por Postgres (bypassa RLS).
-- =========================================================
alter table usuarios enable row level security;
alter table solicitantes enable row level security;
alter table categorias enable row level security;
alter table tickets enable row level security;
alter table comentarios enable row level security;
alter table adjuntos enable row level security;
alter table historial_estados enable row level security;
alter table analisis_ia enable row level security;
alter table articulos_kb enable row level security;
alter table sla_config enable row level security;

-- =========================================================
-- Datos semilla mínimos para poder probar el sistema
-- =========================================================
insert into categorias (nombre) values
    ('Redes'), ('Hardware'), ('Software'), ('Accesos'), ('Matrícula');

insert into usuarios (nombre, email, password_hash, rol) values
    ('Admin Principal', 'admin@helpdeskai.com', '$2a$10$CAMBIAR_ESTE_HASH', 'ADMIN');
