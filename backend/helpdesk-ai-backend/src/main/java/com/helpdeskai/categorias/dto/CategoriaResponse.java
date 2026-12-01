package com.helpdeskai.categorias.dto;

import com.helpdeskai.categorias.Categoria;

/**
 * Lo que la API devuelve de una categoría. Se expone un DTO y no la entidad JPA: así se
 * controla qué datos salen y un cambio en la tabla no rompe el contrato con Angular
 * (interface Categoria { id: number; nombre: string }).
 */
public record CategoriaResponse(Long id, String nombre) {

    public static CategoriaResponse desde(Categoria categoria) {
        return new CategoriaResponse(categoria.getId(), categoria.getNombre());
    }
}
