package com.helpdeskai.auth;

import com.helpdeskai.usuarios.Usuario;
import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.OffsetDateTime;
import java.util.UUID;

/**
 * Una sesión iniciada (un login en un navegador). Su id viaja dentro de los tokens como claim
 * "sid": así un token deja de servir en cuanto su sesión se revoca (al salir, al cambiar la
 * contraseña o al desactivar al usuario), aunque su firma y su fecha sigan siendo válidas.
 */
@Entity
@Table(name = "sesiones")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Sesion {

    @Id
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "usuario_id", nullable = false)
    private Usuario usuario;

    @Column(name = "fecha_creacion", nullable = false)
    private OffsetDateTime fechaCreacion;

    /** Igual al vencimiento del refresh token: después de esa fecha hay que volver a iniciar sesión. */
    @Column(name = "fecha_expiracion", nullable = false)
    private OffsetDateTime fechaExpiracion;

    @Column(name = "fecha_revocacion")
    private OffsetDateTime fechaRevocacion;

    public boolean estaActiva(OffsetDateTime ahora) {
        return fechaRevocacion == null && fechaExpiracion.isAfter(ahora);
    }
}
