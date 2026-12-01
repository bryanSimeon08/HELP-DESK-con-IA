package com.helpdeskai.privacidad;

import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** GET /api/privacidad (público): datos del responsable y plazos que muestra la política de privacidad. */
@RestController
@RequestMapping("/api/privacidad")
@RequiredArgsConstructor
public class PrivacidadController {

    private final PoliticaPrivacidad politica;

    @GetMapping
    public PoliticaPrivacidad.DatosPolitica datos() {
        return politica.datos();
    }
}
