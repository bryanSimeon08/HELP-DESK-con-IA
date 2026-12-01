-- Migración 002: cuentas del personal más seguras.
--  - Bloqueo temporal tras varias contraseñas incorrectas (usuarios.intentos_fallidos / bloqueado_hasta).
--  - Sesiones revocables: cada login crea una fila; sus tokens llevan el id (claim "sid").
--  - Enlaces de un solo uso para restablecer una contraseña olvidada (solo se guarda el hash).
-- Se puede ejecutar más de una vez sin problema (IF NOT EXISTS): así sirve también en las bases
-- creadas con los scripts de database/ antes de usar Flyway (baseline en la V1).
-- Migración de Flyway: el backend la aplica sola al arrancar (spring.flyway). NUNCA editar
-- un archivo V*.sql ya aplicado: Flyway compara su checksum. Un cambio nuevo = un archivo nuevo.

alter table usuarios add column if not exists intentos_fallidos integer not null default 0;
alter table usuarios add column if not exists bloqueado_hasta timestamptz;

create table if not exists sesiones (
    id uuid primary key,
    usuario_id bigint not null references usuarios(id) on delete cascade,
    fecha_creacion timestamptz not null default now(),
    fecha_expiracion timestamptz not null,
    fecha_revocacion timestamptz
);

create index if not exists idx_sesiones_usuario_id on sesiones(usuario_id);

create table if not exists tokens_recuperacion (
    id bigserial primary key,
    usuario_id bigint not null references usuarios(id) on delete cascade,
    token_hash varchar(64) not null unique,
    fecha_creacion timestamptz not null default now(),
    fecha_expiracion timestamptz not null,
    fecha_uso timestamptz
);

create index if not exists idx_tokens_recuperacion_usuario_id on tokens_recuperacion(usuario_id);
