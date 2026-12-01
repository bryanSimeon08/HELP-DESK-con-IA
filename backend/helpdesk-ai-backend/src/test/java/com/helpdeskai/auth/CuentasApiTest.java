package com.helpdeskai.auth;

import com.helpdeskai.email.EmailService;
import com.helpdeskai.usuarios.RolUsuario;
import com.helpdeskai.usuarios.Usuario;
import com.helpdeskai.usuarios.UsuarioRepository;
import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

import static org.hamcrest.Matchers.containsString;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.timeout;
import static org.mockito.Mockito.verify;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/**
 * Cuentas del personal: sesiones revocables, bloqueo por intentos, cambio y recuperación de la
 * contraseña y edición de usuarios. Cada prueba crea sus propios usuarios (correo único).
 */
@SpringBootTest(properties = {
        "spring.datasource.url=jdbc:h2:mem:cuentas;DB_CLOSE_DELAY=-1",
        "spring.datasource.username=sa",
        "spring.datasource.password=",
        "spring.jpa.hibernate.ddl-auto=create-drop",
        "app.cuentas.intentos-maximos=3",
        // Los límites por IP tienen su propia prueba (LimitePeticionesFilterTest).
        "app.limites.login-por-ip=1000",
        "app.limites.recuperacion-por-ip=1000"
})
@AutoConfigureMockMvc
class CuentasApiTest {

    private static final String CLAVE = "Clave12345";

    @Autowired private MockMvc mockMvc;
    @Autowired private UsuarioRepository usuarioRepository;
    @Autowired private PasswordEncoder passwordEncoder;
    @MockitoBean private EmailService emailService;

    // ---------- Sesiones ----------

    @Test
    void salirRevocaLaSesionYSusTokensDejanDeServir() throws Exception {
        String email = crearUsuario(RolUsuario.TECNICO);
        String login = loginOk(email, CLAVE);
        String access = JsonPath.read(login, "$.token");
        String refresh = JsonPath.read(login, "$.refreshToken");

        perfil(access).andExpect(status().isOk());

        mockMvc.perform(post("/api/auth/logout").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"refreshToken\":\"" + refresh + "\"}"))
                .andExpect(status().isNoContent());

        perfil(access).andExpect(status().isUnauthorized());
        refrescar(refresh).andExpect(status().isUnauthorized());
    }

    @Test
    void desactivarAUnUsuarioCierraSusSesiones() throws Exception {
        String admin = tokenDe(crearUsuario(RolUsuario.ADMIN));
        String email = crearUsuario(RolUsuario.TECNICO);
        String access = tokenDe(email);

        mockMvc.perform(put("/api/usuarios/{id}/estado", idDe(email)).header("Authorization", "Bearer " + admin)
                        .contentType(MediaType.APPLICATION_JSON).content("{\"activo\":false}"))
                .andExpect(status().isOk());

        perfil(access).andExpect(status().isUnauthorized());
    }

    // ---------- Bloqueo por intentos ----------

    @Test
    void tresClavesIncorrectasBloqueanLaCuentaAunqueLuegoAcierte() throws Exception {
        String email = crearUsuario(RolUsuario.TECNICO);

        login(email, "incorrecta1").andExpect(status().isUnauthorized());
        login(email, "incorrecta2").andExpect(status().isUnauthorized());
        login(email, "incorrecta3")
                .andExpect(status().isTooManyRequests())
                .andExpect(header().exists("Retry-After"))
                .andExpect(jsonPath("$.mensaje", containsString("bloqueada")));

        // Bloqueada: ni con la clave correcta (no se puede seguir probando).
        login(email, CLAVE).andExpect(status().isTooManyRequests());

        // El administrador la ve bloqueada y al ponerle una clave nueva la desbloquea.
        String admin = tokenDe(crearUsuario(RolUsuario.ADMIN));
        mockMvc.perform(get("/api/usuarios").header("Authorization", "Bearer " + admin))
                .andExpect(jsonPath("$[?(@.email == '" + email + "')].bloqueado").value(true));
        mockMvc.perform(put("/api/usuarios/{id}/clave", idDe(email)).header("Authorization", "Bearer " + admin)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"claveNueva\":\"Nueva12345\",\"confirmarClave\":\"Nueva12345\"}"))
                .andExpect(status().isNoContent());

        login(email, "Nueva12345").andExpect(status().isOk());
    }

    @Test
    void unLoginCorrectoReiniciaElContadorDeIntentos() throws Exception {
        String email = crearUsuario(RolUsuario.TECNICO);
        login(email, "incorrecta1").andExpect(status().isUnauthorized());
        login(email, "incorrecta2").andExpect(status().isUnauthorized());
        login(email, CLAVE).andExpect(status().isOk());

        login(email, "incorrecta3").andExpect(status().isUnauthorized());
        login(email, "incorrecta4").andExpect(status().isUnauthorized());
        login(email, CLAVE).andExpect(status().isOk());
    }

    @Test
    void unCorreoQueNoExisteNoSeBloqueaYRespondeIgual() throws Exception {
        for (int i = 0; i < 5; i++) {
            login("nadie-" + System.nanoTime() + "@smarthelp.com", "incorrecta").andExpect(status().isUnauthorized());
        }
    }

    // ---------- Cambiar mi contraseña ----------

    @Test
    void cambiarMiClaveValidaLaActualYCierraMisOtrasSesiones() throws Exception {
        String email = crearUsuario(RolUsuario.TECNICO);
        String otraSesion = tokenDe(email);   // p. ej. un celular
        String actual = tokenDe(email);       // este navegador

        cambiarClave(actual, "incorrecta", "Nueva12345", "Nueva12345")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errores.claveActual").value("La contraseña actual no es correcta."));
        cambiarClave(actual, CLAVE, CLAVE, CLAVE)
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errores.claveDistinta").exists());
        cambiarClave(actual, CLAVE, "Nueva12345", "Otra12345")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errores.clavesCoinciden").exists());
        cambiarClave(actual, CLAVE, "corta", "corta")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errores.claveNueva").exists());

        cambiarClave(actual, CLAVE, "Nueva12345", "Nueva12345").andExpect(status().isNoContent());

        perfil(actual).andExpect(status().isOk());
        perfil(otraSesion).andExpect(status().isUnauthorized());
        login(email, CLAVE).andExpect(status().isUnauthorized());
        login(email, "Nueva12345").andExpect(status().isOk());
    }

    // ---------- ¿Olvidaste tu contraseña? ----------

    @Test
    void olvideClaveRespondeIgualExistaONoElCorreo() throws Exception {
        String email = crearUsuario(RolUsuario.TECNICO);
        String desconocido = "nadie-" + System.nanoTime() + "@smarthelp.com";

        String paraDesconocido = olvideClave(desconocido).andExpect(status().isAccepted())
                .andReturn().getResponse().getContentAsString();
        String paraExistente = olvideClave(email).andExpect(status().isAccepted())
                .andReturn().getResponse().getContentAsString();

        org.junit.jupiter.api.Assertions.assertEquals(paraDesconocido, paraExistente);
        verify(emailService, timeout(3000)).enviarRecuperacionClave(eq(email), any(), any(), anyLong());
        verify(emailService, never()).enviarRecuperacionClave(eq(desconocido), any(), any(), anyLong());
    }

    @Test
    void elEnlaceCambiaLaClaveUnaSolaVezYCierraLasSesiones() throws Exception {
        String email = crearUsuario(RolUsuario.TECNICO);
        String refreshAnterior = JsonPath.read(loginOk(email, CLAVE), "$.refreshToken");

        String token = pedirEnlace(email);
        restablecer(token, "Nueva12345").andExpect(status().isNoContent());

        restablecer(token, "Otra12345")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errores.token", containsString("no es válido")));
        refrescar(refreshAnterior).andExpect(status().isUnauthorized());
        login(email, CLAVE).andExpect(status().isUnauthorized());
        login(email, "Nueva12345").andExpect(status().isOk());
    }

    @Test
    void pedirUnEnlaceNuevoAnulaElAnterior() throws Exception {
        String email = crearUsuario(RolUsuario.TECNICO);
        String primero = pedirEnlace(email);
        String segundo = pedirEnlace(email);

        restablecer(primero, "Nueva12345").andExpect(status().isBadRequest());
        restablecer(segundo, "Nueva12345").andExpect(status().isNoContent());
    }

    @Test
    void unEnlaceInventadoNoSirve() throws Exception {
        restablecer("token-inventado", "Nueva12345")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errores.token").exists());
    }

    // ---------- Editar usuarios (ADMIN) ----------

    @Test
    void elAdminEditaNombreCorreoYRolYLaSesionDelEditadoSeCierra() throws Exception {
        String admin = tokenDe(crearUsuario(RolUsuario.ADMIN));
        String email = crearUsuario(RolUsuario.TECNICO);
        String sesionDelTecnico = tokenDe(email);
        String nuevoEmail = "editado-" + System.nanoTime() + "@smarthelp.com";

        editar(admin, idDe(email), "Ana Editada", nuevoEmail, "ADMIN")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.nombre").value("Ana Editada"))
                .andExpect(jsonPath("$.email").value(nuevoEmail))
                .andExpect(jsonPath("$.rol").value("ADMIN"));

        perfil(sesionDelTecnico).andExpect(status().isUnauthorized());
        login(nuevoEmail, CLAVE).andExpect(status().isOk()).andExpect(jsonPath("$.rol").value("ADMIN"));
    }

    @Test
    void noSePuedeUsarElCorreoDeOtraCuenta() throws Exception {
        String admin = tokenDe(crearUsuario(RolUsuario.ADMIN));
        String ocupado = crearUsuario(RolUsuario.TECNICO);
        String email = crearUsuario(RolUsuario.TECNICO);

        editar(admin, idDe(email), "Otro Nombre", ocupado, "TECNICO")
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.errores.email").exists());
    }

    @Test
    void elAdminNoPuedeQuitarseElRolNiDesactivarseNiFijarseLaClave() throws Exception {
        String email = crearUsuario(RolUsuario.ADMIN);
        String admin = tokenDe(email);
        Long id = idDe(email);

        editar(admin, id, "Admin", email, "TECNICO").andExpect(status().isUnprocessableEntity());
        mockMvc.perform(put("/api/usuarios/{id}/estado", id).header("Authorization", "Bearer " + admin)
                        .contentType(MediaType.APPLICATION_JSON).content("{\"activo\":false}"))
                .andExpect(status().isUnprocessableEntity());
        mockMvc.perform(put("/api/usuarios/{id}/clave", id).header("Authorization", "Bearer " + admin)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"claveNueva\":\"Nueva12345\",\"confirmarClave\":\"Nueva12345\"}"))
                .andExpect(status().isUnprocessableEntity());
    }

    @Test
    void unTecnicoNoPuedeEditarUsuariosNiFijarClaves() throws Exception {
        String tecnico = tokenDe(crearUsuario(RolUsuario.TECNICO));
        Long otro = idDe(crearUsuario(RolUsuario.TECNICO));

        editar(tecnico, otro, "Nombre", "x-" + System.nanoTime() + "@smarthelp.com", "TECNICO")
                .andExpect(status().isForbidden());
        mockMvc.perform(put("/api/usuarios/{id}/clave", otro).header("Authorization", "Bearer " + tecnico)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"claveNueva\":\"Nueva12345\",\"confirmarClave\":\"Nueva12345\"}"))
                .andExpect(status().isForbidden());
    }

    // ---------- Ayudantes ----------

    private String crearUsuario(RolUsuario rol) {
        String email = rol.name().toLowerCase() + "-" + System.nanoTime() + "@smarthelp.com";
        usuarioRepository.save(Usuario.builder().nombre("Usuario " + rol).email(email)
                .passwordHash(passwordEncoder.encode(CLAVE)).rol(rol).activo(true).build());
        return email;
    }

    private Long idDe(String email) {
        return usuarioRepository.findByEmail(email).orElseThrow().getId();
    }

    private ResultActions login(String email, String clave) throws Exception {
        return mockMvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                .content("{\"email\":\"" + email + "\",\"password\":\"" + clave + "\"}"));
    }

    private String loginOk(String email, String clave) throws Exception {
        return login(email, clave).andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
    }

    private String tokenDe(String email) throws Exception {
        return JsonPath.read(loginOk(email, CLAVE), "$.token");
    }

    private ResultActions perfil(String access) throws Exception {
        return mockMvc.perform(get("/api/perfil").header("Authorization", "Bearer " + access));
    }

    private ResultActions refrescar(String refresh) throws Exception {
        return mockMvc.perform(post("/api/auth/refresh").contentType(MediaType.APPLICATION_JSON)
                .content("{\"refreshToken\":\"" + refresh + "\"}"));
    }

    private ResultActions cambiarClave(String access, String actual, String nueva, String confirmacion) throws Exception {
        return mockMvc.perform(put("/api/perfil/clave").header("Authorization", "Bearer " + access)
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"claveActual\":\"" + actual + "\",\"claveNueva\":\"" + nueva
                        + "\",\"confirmarClave\":\"" + confirmacion + "\"}"));
    }

    private ResultActions olvideClave(String email) throws Exception {
        return mockMvc.perform(post("/api/auth/olvide-clave").contentType(MediaType.APPLICATION_JSON)
                .content("{\"email\":\"" + email + "\"}"));
    }

    /** Pide el enlace y devuelve el token que viajó en el correo. */
    private String pedirEnlace(String email) throws Exception {
        org.mockito.Mockito.clearInvocations(emailService);
        olvideClave(email).andExpect(status().isAccepted());
        ArgumentCaptor<String> enlace = ArgumentCaptor.forClass(String.class);
        verify(emailService, timeout(3000)).enviarRecuperacionClave(eq(email), any(), enlace.capture(), anyLong());
        return enlace.getValue().substring(enlace.getValue().indexOf("token=") + "token=".length());
    }

    private ResultActions restablecer(String token, String clave) throws Exception {
        return mockMvc.perform(post("/api/auth/restablecer-clave").contentType(MediaType.APPLICATION_JSON)
                .content("{\"token\":\"" + token + "\",\"claveNueva\":\"" + clave + "\",\"confirmarClave\":\"" + clave + "\"}"));
    }

    private ResultActions editar(String access, Long id, String nombre, String email, String rol) throws Exception {
        return mockMvc.perform(put("/api/usuarios/{id}", id).header("Authorization", "Bearer " + access)
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"nombre\":\"" + nombre + "\",\"email\":\"" + email + "\",\"rol\":\"" + rol + "\"}"));
    }
}
