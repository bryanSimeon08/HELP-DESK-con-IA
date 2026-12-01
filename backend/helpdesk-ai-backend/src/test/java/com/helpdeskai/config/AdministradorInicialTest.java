package com.helpdeskai.config;

import com.helpdeskai.usuarios.RolUsuario;
import com.helpdeskai.usuarios.Usuario;
import com.helpdeskai.usuarios.UsuarioRepository;
import org.junit.jupiter.api.MethodOrderer;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestMethodOrder;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.web.servlet.MockMvc;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/** Instalación nueva: ADMIN_EMAIL / ADMIN_PASSWORD crean el primer administrador al arrancar. */
@SpringBootTest(properties = {
        "spring.datasource.url=jdbc:h2:mem:admininicial;DB_CLOSE_DELAY=-1",
        "spring.datasource.username=sa",
        "spring.datasource.password=",
        "spring.jpa.hibernate.ddl-auto=create-drop",
        "app.admin-inicial.email=jefe@miempresa.com",
        "app.admin-inicial.password=Inicial2026"
})
@AutoConfigureMockMvc
// Comparten la base: la prueba que cambia la clave del admin va al final (orden alfabético).
@TestMethodOrder(MethodOrderer.MethodName.class)
class AdministradorInicialTest {

    @Autowired private UsuarioRepository usuarioRepository;
    @Autowired private PasswordEncoder passwordEncoder;
    @Autowired private AdministradorInicial administradorInicial;
    @Autowired private MockMvc mockMvc;

    @Test
    void alArrancarCreaElAdministradorConLaClaveIndicada() {
        Usuario admin = usuarioRepository.findByEmail("jefe@miempresa.com").orElseThrow();
        assertEquals(RolUsuario.ADMIN, admin.getRol());
        assertTrue(admin.isActivo());
        assertTrue(passwordEncoder.matches("Inicial2026", admin.getPasswordHash()));
    }

    @Test
    void nuncaCambiaLaClaveDeUnaCuentaQueYaTieneUnaYDesactivaLasSemillas() {
        Usuario admin = usuarioRepository.findByEmail("jefe@miempresa.com").orElseThrow();
        admin.setPasswordHash(passwordEncoder.encode("LaQueEligio1"));
        usuarioRepository.save(admin);
        Usuario semilla = usuarioRepository.save(Usuario.builder().nombre("Admin Principal")
                .email("semilla-" + System.nanoTime() + "@helpdeskai.com")
                .passwordHash(AdministradorInicial.HASH_SEMILLA + "_ESTE_HASH").rol(RolUsuario.ADMIN).activo(true).build());

        administradorInicial.run(null);

        assertTrue(passwordEncoder.matches("LaQueEligio1",
                usuarioRepository.findByEmail("jefe@miempresa.com").orElseThrow().getPasswordHash()));
        assertFalse(usuarioRepository.findById(semilla.getId()).orElseThrow().isActivo());
    }

    @Test
    void elHealthcheckEsPublicoYNoMuestraDetalles() throws Exception {
        mockMvc.perform(get("/actuator/health"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("UP"))
                .andExpect(jsonPath("$.components").doesNotExist());
    }
}
