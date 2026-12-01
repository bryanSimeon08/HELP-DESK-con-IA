package com.helpdeskai.dev;

import io.zonky.test.db.postgres.embedded.EmbeddedPostgres;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;

import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.Statement;

/**
 * PostgreSQL EMBEBIDO para desarrollo y demos, sin instalar nada ni tocar la base real.
 *
 * Levanta un PostgreSQL real en localhost:5433 (usuario/clave/BD: postgres), carga
 * el esquema inicial (V1 de Flyway) la primera vez y crea usuarios de prueba. Los datos se guardan en
 * target/pg-local y sobreviven entre ejecuciones (se borran con "mvn clean").
 *
 * Ejecutar (desde backend/helpdesk-ai-backend):
 *   ./mvnw exec:java -Dexec.mainClass=com.helpdeskai.dev.BaseDatosLocal -Dexec.classpathScope=test
 *
 * Y el backend apuntando a esta base:
 *   DB_URL=jdbc:postgresql://localhost:5433/postgres DB_USER=postgres DB_PASSWORD=postgres ./mvnw spring-boot:run
 *
 * Usuarios de prueba (SOLO para esta base local):
 *   admin@helpdeskai.com    / Admin123!   (ADMIN)
 *   tecnico@helpdeskai.com  / Tecnico123! (TECNICO)
 */
public class BaseDatosLocal {

    static final int PUERTO = 5433;

    public static void main(String[] args) throws Exception {
        Path backend = ubicarBackend();
        Path datos = backend.resolve("target").resolve("pg-local");
        boolean primeraVez = !Files.exists(datos.resolve("PG_VERSION"));

        EmbeddedPostgres pg = EmbeddedPostgres.builder()
                .setPort(PUERTO)
                .setDataDirectory(datos)
                .setCleanDataDirectory(false)
                .start();

        if (primeraVez) {
            try (Connection con = pg.getPostgresDatabase().getConnection()) {
                cargarEsquema(con, backend.resolve("src/main/resources/db/migration/V1__esquema_inicial.sql"));
                crearUsuariosDePrueba(con);
            }
            System.out.println("Esquema inicial cargado y usuarios de prueba creados (Flyway aplica el resto al arrancar el backend).");
        }

        System.out.println("PostgreSQL local listo en jdbc:postgresql://localhost:" + PUERTO + "/postgres (Ctrl+C para detener)");
        Runtime.getRuntime().addShutdownHook(new Thread(() -> {
            try {
                pg.close();
            } catch (Exception ignored) {
            }
        }));
        Thread.currentThread().join();
    }

    /** Carpeta backend/helpdesk-ai-backend, se ejecute desde ahí o desde la raíz del repositorio. */
    private static Path ubicarBackend() {
        Path actual = Path.of("").toAbsolutePath();
        return Files.exists(actual.resolve("pom.xml")) ? actual : actual.resolve("backend").resolve("helpdesk-ai-backend");
    }

    private static void cargarEsquema(Connection con, Path schema) throws Exception {
        String sql = Files.readString(schema);
        try (Statement st = con.createStatement()) {
            // gen_random_uuid() ya viene incluido en PostgreSQL 13+; la extensión pgcrypto
            // es opcional y puede no estar en los binarios embebidos.
            st.execute("create extension if not exists pgcrypto");
        } catch (Exception e) {
            System.out.println("pgcrypto no disponible: se usa gen_random_uuid() nativo.");
        }
        try (Statement st = con.createStatement()) {
            st.execute(sql.replace("create extension if not exists pgcrypto;", ""));
        }
    }

    private static void crearUsuariosDePrueba(Connection con) throws Exception {
        BCryptPasswordEncoder bcrypt = new BCryptPasswordEncoder();

        try (PreparedStatement ps = con.prepareStatement(
                "update usuarios set password_hash = ? where email = 'admin@helpdeskai.com'")) {
            ps.setString(1, bcrypt.encode("Admin123!"));
            ps.executeUpdate();
        }
        try (PreparedStatement ps = con.prepareStatement(
                "insert into usuarios (nombre, email, password_hash, rol) values ('Juan Pérez', 'tecnico@helpdeskai.com', ?, 'TECNICO')")) {
            ps.setString(1, bcrypt.encode("Tecnico123!"));
            ps.executeUpdate();
        }
    }
}
