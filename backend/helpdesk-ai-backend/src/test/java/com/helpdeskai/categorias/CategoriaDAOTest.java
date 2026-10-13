package com.helpdeskai.categorias;

import com.helpdeskai.categorias.dto.CategoriaRequest;
import com.helpdeskai.common.BusinessException;
import com.helpdeskai.tickets.Ticket;
import com.helpdeskai.tickets.TicketRepository;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.context.annotation.Import;

import static org.junit.jupiter.api.Assertions.*;

/** CRUD completo del DAO con EntityManager (persist, find, merge, remove) y sus reglas de negocio. */
@DataJpaTest(properties = "spring.jpa.hibernate.ddl-auto=create-drop")
@Import({CategoriaDAOImpl.class, CategoriaService.class})
class CategoriaDAOTest {

    @Autowired private CategoriaDAO dao;
    @Autowired private CategoriaService service;
    @Autowired private TicketRepository ticketRepository;
    @Autowired private EntityManager entityManager;

    private CategoriaRequest request(String nombre) {
        CategoriaRequest r = new CategoriaRequest();
        r.setNombre(nombre);
        return r;
    }

    @Test
    void crudCompletoConEntityManager() {
        // C: persist asigna el id generado
        Categoria redes = Categoria.builder().nombre("Redes").build();
        dao.save(redes);
        assertNotNull(redes.getId());

        // R: find por clave primaria y listado JPQL ordenado
        dao.save(Categoria.builder().nombre("Accesos").build());
        entityManager.flush();
        entityManager.clear();
        assertEquals("Redes", dao.findById(redes.getId()).getNombre());
        assertEquals("Accesos", dao.findAll().get(0).getNombre());
        assertNull(dao.findById(9999L));

        // U: merge actualiza la fila con ese id
        Categoria editada = Categoria.builder().id(redes.getId()).nombre("Redes y WiFi").build();
        dao.update(editada);
        entityManager.flush();
        entityManager.clear();
        assertEquals("Redes y WiFi", dao.findById(redes.getId()).getNombre());

        // D: remove
        dao.delete(dao.findById(redes.getId()));
        entityManager.flush();
        assertNull(dao.findById(redes.getId()));
    }

    @Test
    void existsByNombreUsaParametroConNombreSinDistinguirMayusculas() {
        dao.save(Categoria.builder().nombre("Hardware").build());
        assertTrue(dao.existsByNombre("hardware"));
        assertTrue(dao.existsByNombre("  HARDWARE "));
        assertFalse(dao.existsByNombre("Software"));
    }

    @Test
    void noSePuedeCrearUnaCategoriaDuplicada() {
        service.crear(request("Software"));
        assertThrows(BusinessException.class, () -> service.crear(request("software")));
    }

    @Test
    void noSePuedeEliminarUnaCategoriaConTickets() {
        Categoria redes = service.crear(request("Redes"));
        ticketRepository.save(Ticket.builder().titulo("Sin internet").descripcion("x").categoria(redes).build());

        assertThrows(BusinessException.class, () -> service.eliminar(redes.getId()));
        assertNotNull(dao.findById(redes.getId()));
    }
}
