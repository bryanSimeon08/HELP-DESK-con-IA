package com.helpdeskai.solicitantes;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.OffsetDateTime;

@Entity
@Table(name = "solicitantes")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Solicitante {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 120)
    private String nombre;

    @Column(nullable = false, length = 150)
    private String email;

    @Column(length = 20)
    private String telefono;

    @Column(name = "fecha_creacion", insertable = false, updatable = false)
    private OffsetDateTime fechaCreacion;

    /** Cuándo aceptó la política de privacidad (Ley 29733) y qué versión aceptó. */
    @Column(name = "fecha_consentimiento")
    private OffsetDateTime fechaConsentimiento;

    @Column(name = "version_politica", length = 20)
    private String versionPolitica;

    /** Si tiene fecha, sus datos personales ya se reemplazaron (fin del plazo de conservación). */
    @Column(name = "fecha_anonimizacion")
    private OffsetDateTime fechaAnonimizacion;
}
