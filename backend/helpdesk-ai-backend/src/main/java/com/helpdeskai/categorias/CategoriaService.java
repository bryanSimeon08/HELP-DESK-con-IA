package com.helpdeskai.categorias;

import com.helpdeskai.categorias.dto.CategoriaRequest;
import com.helpdeskai.common.BusinessException;
import com.helpdeskai.common.RecursoDuplicadoException;
import com.helpdeskai.common.ResourceNotFoundException;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/**
 * CRUD de categorías sobre el DAO con EntityManager.
 * Regla: lo que MODIFICA la base de datos (crear, actualizar, eliminar) va con @Transactional;
 * lo que solo LEE usa @Transactional(readOnly = true).
 */
@Service
@RequiredArgsConstructor
public class CategoriaService {

    private final CategoriaDAO categoriaDAO;

    @Transactional(readOnly = true)
    public List<Categoria> listarTodas() {
        return categoriaDAO.findAll();
    }

    @Transactional(readOnly = true)
    public Categoria obtenerPorId(Long id) {
        Categoria categoria = categoriaDAO.findById(id);
        if (categoria == null) {
            throw new ResourceNotFoundException("Categoría no encontrada");
        }
        return categoria;
    }

    @Transactional
    public Categoria crear(CategoriaRequest request) {
        String nombre = request.getNombre().trim();
        if (categoriaDAO.existsByNombre(nombre)) {
            throw new RecursoDuplicadoException("nombre", "Ya existe una categoría con ese nombre.");
        }
        Categoria categoria = Categoria.builder().nombre(nombre).build();
        categoriaDAO.save(categoria);
        return categoria;
    }

    @Transactional
    public Categoria actualizar(Long id, CategoriaRequest request) {
        Categoria categoria = obtenerPorId(id);
        String nombre = request.getNombre().trim();
        if (!categoria.getNombre().equalsIgnoreCase(nombre) && categoriaDAO.existsByNombre(nombre)) {
            throw new RecursoDuplicadoException("nombre", "Ya existe una categoría con ese nombre.");
        }
        categoria.setNombre(nombre);
        return categoriaDAO.update(categoria);
    }

    @Transactional
    public void eliminar(Long id) {
        Categoria categoria = obtenerPorId(id);
        if (categoriaDAO.contarTicketsDeCategoria(id) > 0) {
            throw new BusinessException("No se puede eliminar: hay tickets registrados con esta categoría.");
        }
        categoriaDAO.delete(categoria);
    }
}
