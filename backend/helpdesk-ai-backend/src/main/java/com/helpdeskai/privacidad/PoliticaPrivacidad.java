package com.helpdeskai.privacidad;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

/**
 * Datos de la política de privacidad (Ley 29733 de Protección de Datos Personales y su reglamento).
 * Los datos del responsable del tratamiento los completa cada empresa por variables de entorno:
 * no se escriben en el código ni hace falta recompilar el frontend para cambiarlos.
 */
@Component
public class PoliticaPrivacidad {

    private final String version;
    private final String responsable;
    private final String ruc;
    private final String direccion;
    private final String correoContacto;
    private final int mesesRetencion;

    public PoliticaPrivacidad(@Value("${app.privacidad.version-politica:1.0}") String version,
                              @Value("${app.privacidad.responsable:}") String responsable,
                              @Value("${app.privacidad.ruc:}") String ruc,
                              @Value("${app.privacidad.direccion:}") String direccion,
                              @Value("${app.privacidad.correo-contacto:}") String correoContacto,
                              @Value("${app.privacidad.meses-retencion:24}") int mesesRetencion) {
        this.version = version;
        this.responsable = responsable;
        this.ruc = ruc;
        this.direccion = direccion;
        this.correoContacto = correoContacto;
        this.mesesRetencion = mesesRetencion;
    }

    /** Versión vigente: se guarda junto con cada consentimiento para saber qué texto aceptó la persona. */
    public String version() {
        return version;
    }

    public int mesesRetencion() {
        return mesesRetencion;
    }

    public DatosPolitica datos() {
        return new DatosPolitica(version, responsable, ruc, direccion, correoContacto, mesesRetencion);
    }

    /** Lo que muestra la página /privacidad. Un campo vacío = la empresa aún no lo configuró. */
    public record DatosPolitica(String version, String responsable, String ruc, String direccion,
                                String correoContacto, int mesesRetencion) {
    }
}
