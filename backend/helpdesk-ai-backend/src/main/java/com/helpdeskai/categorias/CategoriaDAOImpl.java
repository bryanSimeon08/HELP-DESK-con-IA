package com.helpdeskai.categorias;

import jakarta.persistence.EntityManager;
import jakarta.persistence.TypedQuery;
import org.springframework.stereotype.Repository;

import java.util.List;

/**
 * Implementación del DAO con EntityManager.
 *
 *   C  Create  → entityManager.persist(obj)
 *   R  Read    → entityManager.find(Clase.class, id)  /  createQuery(JPQL)
 *   U  Update  → entityManager.merge(obj)
 *   D  Delete  → entityManager.remove(obj)
 *
 * Los límites de la transacción (@Transactional) los define CategoriaService,
 * no el DAO: es responsabilidad de la capa de servicio.
 */
@Repository
public class CategoriaDAOImpl implements CategoriaDAO {

    private final EntityManager entityManager;

    public CategoriaDAOImpl(EntityManager entityManager) {
        this.entityManager = entityManager;
    }

    @Override
    public List<Categoria> findAll() {
        // JPQL usa el nombre de la ENTIDAD (Categoria) y sus atributos, no la tabla.
        return entityManager
                .createQuery("SELECT c FROM Categoria c ORDER BY c.nombre", Categoria.class)
                .getResultList();
    }

    @Override
    public Categoria findById(Long id) {
        // find() devuelve null si no existe.
        return entityManager.find(Categoria.class, id);
    }

    @Override
    public boolean existsByNombre(String nombre) {
        // Parámetro con nombre (:nombre): el valor nunca se concatena en la consulta.
        TypedQuery<Long> query = entityManager.createQuery(
                "SELECT COUNT(c) FROM Categoria c WHERE LOWER(c.nombre) = LOWER(:nombre)", Long.class);
        query.setParameter("nombre", nombre.trim());
        return query.getSingleResult() > 0;
    }

    @Override
    public long contarTicketsDeCategoria(Long categoriaId) {
        return entityManager.createQuery(
                        "SELECT COUNT(t) FROM Ticket t WHERE t.categoria.id = :id", Long.class)
                .setParameter("id", categoriaId)
                .getSingleResult();
    }

    @Override
    public void save(Categoria categoria) {
        // Tras persist(), la categoría ya tiene el id generado por la base de datos.
        entityManager.persist(categoria);
    }

    @Override
    public Categoria update(Categoria categoria) {
        // merge() actualiza la fila cuyo id coincide con el del objeto.
        return entityManager.merge(categoria);
    }

    @Override
    public void delete(Categoria categoria) {
        // remove() necesita una entidad gestionada: si viene "suelta" se adjunta primero.
        entityManager.remove(entityManager.contains(categoria) ? categoria : entityManager.merge(categoria));
    }
}
