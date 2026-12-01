-- Migración 003: Ley 29733 de Protección de Datos Personales.
--  - Consentimiento del solicitante: cuándo aceptó la política de privacidad y qué versión.
--  - Marca de anonimización al vencer el plazo de conservación de sus datos.
-- Se puede ejecutar más de una vez sin problema (IF NOT EXISTS): así sirve también en las bases
-- creadas con los scripts de database/ antes de usar Flyway (baseline en la V1).
-- Migración de Flyway: el backend la aplica sola al arrancar (spring.flyway). NUNCA editar
-- un archivo V*.sql ya aplicado: Flyway compara su checksum. Un cambio nuevo = un archivo nuevo.

alter table solicitantes add column if not exists fecha_consentimiento timestamptz;
alter table solicitantes add column if not exists version_politica varchar(20);
alter table solicitantes add column if not exists fecha_anonimizacion timestamptz;
