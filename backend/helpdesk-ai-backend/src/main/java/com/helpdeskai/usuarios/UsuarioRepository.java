package com.helpdeskai.usuarios;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.transaction.annotation.Transactional;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.Optional;

public interface UsuarioRepository extends JpaRepository<Usuario, Long> {
    Optional<Usuario> findByEmail(String email);
    List<Usuario> findByRolAndActivoTrue(RolUsuario rol);
    boolean existsByEmail(String email);
    boolean existsByEmailAndIdNot(String email, Long id);
    long countByRolAndActivoTrue(RolUsuario rol);

    // ---------- Intentos de inicio de sesión ----------
    // UPDATE directos (atómicos): dos intentos simultáneos no pisan el contador del otro.
    // Llevan su propia transacción porque el login falla con excepción y no debe deshacerlos.

    @Transactional
    @Modifying
    @Query("update Usuario u set u.intentosFallidos = u.intentosFallidos + 1 where u.email = :email")
    int sumarIntentoFallido(@Param("email") String email);

    /** Bloquea la cuenta si llegó al máximo de intentos. Devuelve 1 si la bloqueó. */
    @Transactional
    @Modifying
    @Query("""
            update Usuario u set u.bloqueadoHasta = :hasta, u.intentosFallidos = 0
            where u.email = :email and u.intentosFallidos >= :maximo
            """)
    int bloquearSiSuperaIntentos(@Param("email") String email, @Param("maximo") int maximo,
                                 @Param("hasta") OffsetDateTime hasta);

    @Transactional
    @Modifying
    @Query("update Usuario u set u.intentosFallidos = 0, u.bloqueadoHasta = null where u.id = :id")
    void reiniciarIntentos(@Param("id") Long id);
}
