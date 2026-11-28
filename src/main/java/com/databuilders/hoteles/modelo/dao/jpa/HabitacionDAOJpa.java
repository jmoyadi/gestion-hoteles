package com.databuilders.hoteles.modelo.dao.jpa;

import com.databuilders.hoteles.excepciones.ElementoDuplicadoException;
import com.databuilders.hoteles.excepciones.ElementoNoEncontradoException;
import com.databuilders.hoteles.excepciones.PersistenciaException;
import com.databuilders.hoteles.modelo.EstadoReserva;
import com.databuilders.hoteles.modelo.Habitacion;
import com.databuilders.hoteles.modelo.Hotel;
import com.databuilders.hoteles.modelo.dao.HabitacionDAO;
import jakarta.persistence.EntityManager;
import jakarta.persistence.EntityTransaction;
import jakarta.persistence.PersistenceException;

import java.time.LocalDate;
import java.util.List;

/**
 * Implementación JPA de HabitacionDAO: la misma interfaz que
 * HabitacionDAOJdbc.
 *
 * Aquí se ve la ventaja del mapeo de la herencia (JOINED):
 * - Para guardar, basta con persist. JPA sabe por la clase del objeto
 *   (Estandar, Superior o Suite) en qué subtabla va cada parte, rellena la
 *   columna tipo y hace los dos INSERT en la misma transacción. En JDBC hacía
 *   falta un INSERT en habitacion, otro en la subtabla y un método para
 *   elegir el tipo.
 * - Para leer, una consulta sobre Habitacion devuelve cada objeto ya con su
 *   subclase: JPA hace los JOIN con las subtablas.
 *
 * Creada con ayuda de IA (Claude) en el Producto 4.
 */
public class HabitacionDAOJpa implements HabitacionDAO {

    // Consulta polimórfica: devuelve Estandar, Superior y Suite
    private static final String LISTAR_POR_HOTEL =
            "SELECT h FROM Habitacion h WHERE h.hotel.id = :idHotel ORDER BY h.id";

    /*
     * Libres = sin ninguna reserva no cancelada que se solape con las fechas.
     * Es la misma condición que Habitacion.estaDisponible() y que la consulta
     * JDBC: dos estancias se solapan si cada una empieza antes de que acabe
     * la otra. La subconsulta recorre la relación @ManyToMany de Reserva
     * (JOIN r.habitaciones), así que no hace falta nombrar reserva_habitacion.
     */
    private static final String BUSCAR_DISPONIBLES =
            "SELECT h FROM Habitacion h"
                    + " WHERE h.hotel.id = :idHotel"
                    + " AND NOT EXISTS (SELECT r FROM Reserva r JOIN r.habitaciones rh"
                    + "     WHERE rh.id = h.id"
                    + "       AND r.estado <> :cancelada"
                    + "       AND r.fechaSalida > :entrada"
                    + "       AND r.fechaEntrada < :salida)"
                    + " ORDER BY h.id";

    @Override
    public int insertar(int idHotel, Habitacion habitacion) throws ElementoNoEncontradoException,
            ElementoDuplicadoException, PersistenciaException {
        try (EntityManager em = GestorJPA.crearEntityManager()) {
            EntityTransaction transaccion = em.getTransaction();
            try {
                transaccion.begin();
                // Datos ya ha puesto el hotel en la habitación (asignarHotel).
                // Se comprueba que existe para dar el mismo mensaje que JDBC.
                if (em.find(Hotel.class, idHotel) == null) {
                    transaccion.rollback();
                    throw new ElementoNoEncontradoException(
                            "No existe un hotel con el ID " + idHotel + ".");
                }
                // Un solo persist: INSERT en habitacion (con tipo) y en su subtabla
                em.persist(habitacion);
                transaccion.commit();
                return habitacion.getId();

            } catch (PersistenceException e) {
                // Si falla el segundo INSERT, el rollback deshace también el primero
                ErroresJPA.deshacer(transaccion);
                if (ErroresJPA.codigo(e) == ErroresJPA.CLAVE_DUPLICADA) {
                    throw new ElementoDuplicadoException("Ya existe la habitación número "
                            + habitacion.getNumero() + " en ese hotel.");
                }
                if (ErroresJPA.codigo(e) == ErroresJPA.REFERENCIA_INEXISTENTE) {
                    throw new ElementoNoEncontradoException(
                            "No existe un hotel con el ID " + idHotel + ".");
                }
                throw ErroresJPA.persistencia("guardar la habitación", e);
            }
        }
    }

    @Override
    public List<Habitacion> listarPorHotel(int idHotel) throws PersistenciaException {
        try (EntityManager em = GestorJPA.crearEntityManager()) {
            return em.createQuery(LISTAR_POR_HOTEL, Habitacion.class)
                    .setParameter("idHotel", idHotel)
                    .getResultList();
        } catch (PersistenceException e) {
            throw ErroresJPA.persistencia("consultar las habitaciones", e);
        }
    }

    @Override
    public List<Habitacion> buscarDisponibles(int idHotel, LocalDate entrada, LocalDate salida)
            throws PersistenciaException {
        try (EntityManager em = GestorJPA.crearEntityManager()) {
            return em.createQuery(BUSCAR_DISPONIBLES, Habitacion.class)
                    .setParameter("idHotel", idHotel)
                    .setParameter("cancelada", EstadoReserva.CANCELADA)
                    .setParameter("entrada", entrada)
                    .setParameter("salida", salida)
                    .getResultList();
        } catch (PersistenceException e) {
            throw ErroresJPA.persistencia("consultar las habitaciones", e);
        }
    }
}
