-- Migración 001: historial de asignaciones de técnicos.
-- Registra cada vez que un ticket cambia de técnico (quién lo tenía, a quién pasó y quién lo hizo).
-- Se puede ejecutar más de una vez sin problema (IF NOT EXISTS): así sirve también en las bases
-- creadas con los scripts de database/ antes de usar Flyway (baseline en la V1).
-- Migración de Flyway: el backend la aplica sola al arrancar (spring.flyway). NUNCA editar
-- un archivo V*.sql ya aplicado: Flyway compara su checksum. Un cambio nuevo = un archivo nuevo.

create table if not exists historial_asignaciones (
    id bigserial primary key,
    ticket_id bigint not null references tickets(id) on delete cascade,
    asignado_anterior bigint references usuarios(id),
    asignado_a bigint not null references usuarios(id),
    asignado_por bigint references usuarios(id),
    fecha timestamptz not null default now()
);

create index if not exists idx_historial_asignaciones_ticket_id on historial_asignaciones(ticket_id);
