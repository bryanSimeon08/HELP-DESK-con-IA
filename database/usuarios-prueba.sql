-- Usuarios de prueba para una base NUEVA (la carga crear-bd-local.ps1 después de V1__esquema_inicial.sql).
-- Las contraseñas se cifran con BCrypt (pgcrypto), el mismo formato que usa Spring Security.
-- Cambiarlas (o desactivar estos usuarios) antes de usar el sistema con datos reales.
--
--   admin@helpdeskai.com    / Admin123!    (ADMIN)
--   tecnico@helpdeskai.com  / Tecnico123!  (TECNICO)

update usuarios
   set password_hash = crypt('Admin123!', gen_salt('bf', 10))
 where email = 'admin@helpdeskai.com';

insert into usuarios (nombre, email, password_hash, rol)
values ('Juan Pérez', 'tecnico@helpdeskai.com', crypt('Tecnico123!', gen_salt('bf', 10)), 'TECNICO')
on conflict (email) do nothing;
