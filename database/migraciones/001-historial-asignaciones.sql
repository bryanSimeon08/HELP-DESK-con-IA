-- Migración 001: historial de asignaciones de técnicos.
-- Registra cada vez que un ticket cambia de técnico (quién lo tenía, a quién pasó y quién lo hizo).
-- Se puede ejecutar más de una vez sin problema (IF NOT EXISTS).
--
-- La aplican solas crear-bd-local.ps1 (base nueva) y migrar-desde-supabase.ps1 (tras restaurar).
-- En una base que ya existía:
--   powershell -ExecutionPolicy Bypass -File database\aplicar-migraciones.ps1

create table if not exists historial_asignaciones (
    id bigserial primary key,
    ticket_id bigint not null references tickets(id) on delete cascade,
    asignado_anterior bigint references usuarios(id),
    asignado_a bigint not null references usuarios(id),
    asignado_por bigint references usuarios(id),
    fecha timestamptz not null default now()
);

create index if not exists idx_historial_asignaciones_ticket_id on historial_asignaciones(ticket_id);
