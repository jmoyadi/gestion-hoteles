package com.databuilders.hoteles.modelo.dao.jpa;

import com.databuilders.hoteles.excepciones.ElementoNoEncontradoException;
import com.databuilders.hoteles.excepciones.PersistenciaException;
import com.databuilders.hoteles.modelo.Hotel;
import com.databuilders.hoteles.modelo.dao.HotelDAO;
import jakarta.persistence.EntityManager;
import jakarta.persistence.EntityTransaction;
import jakarta.persistence.PersistenceException;

import java.util.List;

/**
 * Implementación JPA de HotelDAO: la misma interfaz que HotelDAOJdbc, con
 * el mismo esquema que ClienteDAOJpa (un EntityManager por operación,
 * transacción solo al modificar datos y consultas JPQL con parámetros).
 *
 * Las habitaciones de cada hotel no se cargan aquí: el atributo es
 * @Transient y Datos las añade con HabitacionDAO, como en el Producto 3.
 *
 * Creada con ayuda de IA (Claude) en el Producto 4.
 */
public class HotelDAOJpa implements HotelDAO {

    private static final String LISTAR =
            "SELECT h FROM Hotel h ORDER BY h.id";
    // Igualdad exacta, pero sin distinguir mayúsculas ni tildes por la
    // ordenación de la tabla: "malaga" encuentra "Málaga".
    private static final String BUSCAR_POR_CIUDAD =
            "SELECT h FROM Hotel h WHERE h.ciudad = :ciudad ORDER BY h.id";

    @Override
    public int insertar(Hotel hotel) throws PersistenciaException {
        try (EntityManager em = GestorJPA.crearEntityManager()) {
            EntityTransaction transaccion = em.getTransaction();
            try {
                transaccion.begin();
                em.persist(hotel);      // INSERT; JPA pone en el objeto el id generado
                transaccion.commit();
                return hotel.getId();
            } catch (PersistenceException e) {
                ErroresJPA.deshacer(transaccion);
                throw ErroresJPA.persistencia("guardar el hotel", e);
            }
        }
    }

    @Override
    public Hotel buscarPorId(int id) throws ElementoNoEncontradoException, PersistenciaException {
        try (EntityManager em = GestorJPA.crearEntityManager()) {
            Hotel hotel = em.find(Hotel.class, id);
            if (hotel == null) {
                throw new ElementoNoEncontradoException("No existe un hotel con el ID " + id + ".");
            }
            return hotel;
        } catch (PersistenceException e) {
            throw ErroresJPA.persistencia("consultar el hotel", e);
        }
    }

    @Override
    public List<Hotel> listar() throws PersistenciaException {
        try (EntityManager em = GestorJPA.crearEntityManager()) {
            return em.createQuery(LISTAR, Hotel.class).getResultList();
        } catch (PersistenceException e) {
            throw ErroresJPA.persistencia("consultar los hoteles", e);
        }
    }

    @Override
    public List<Hotel> buscarPorCiudad(String ciudad) throws PersistenciaException {
        try (EntityManager em = GestorJPA.crearEntityManager()) {
            return em.createQuery(BUSCAR_POR_CIUDAD, Hotel.class)
                    .setParameter("ciudad", ciudad.trim())
                    .getResultList();
        } catch (PersistenceException e) {
            throw ErroresJPA.persistencia("consultar los hoteles", e);
        }
    }
}
