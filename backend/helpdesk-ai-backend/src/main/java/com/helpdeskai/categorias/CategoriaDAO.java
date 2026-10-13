package com.helpdeskai.categorias;

import java.util.List;

/**
 * Patrón DAO (Data Access Object): aísla el acceso a datos de las categorías.
 * Su implementación usa directamente el EntityManager de JPA (persist, find, merge,
 * remove y consultas JPQL), a diferencia del resto de módulos que usan JpaRepository.
 */
public interface CategoriaDAO {

    List<Categoria> findAll();

    Categoria findById(Long id);

    boolean existsByNombre(String nombre);

    long contarTicketsDeCategoria(Long categoriaId);

    void save(Categoria categoria);

    Categoria update(Categoria categoria);

    void delete(Categoria categoria);
}
