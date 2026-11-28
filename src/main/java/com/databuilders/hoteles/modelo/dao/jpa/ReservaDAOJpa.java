package com.databuilders.hoteles.modelo.dao.jpa;

import com.databuilders.hoteles.excepciones.DatosInvalidosException;
import com.databuilders.hoteles.excepciones.ElementoNoEncontradoException;
import com.databuilders.hoteles.excepciones.HabitacionNoDisponibleException;
import com.databuilders.hoteles.excepciones.OperacionNoPermitidaException;
import com.databuilders.hoteles.excepciones.PersistenciaException;
import com.databuilders.hoteles.modelo.Cliente;
import com.databuilders.hoteles.modelo.EstadoReserva;
import com.databuilders.hoteles.modelo.Habitacion;
import com.databuilders.hoteles.modelo.Hotel;
import com.databuilders.hoteles.modelo.Reserva;
import com.databuilders.hoteles.modelo.dao.ReservaDAO;
import jakarta.persistence.EntityManager;
import jakarta.persistence.EntityTransaction;
import jakarta.persistence.LockModeType;
import jakarta.persistence.PersistenceException;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

/**
 * Implementación JPA de ReservaDAO: la misma interfaz que ReservaDAOJdbc.
 *
 * En el Producto 3, crear, cancelar y finalizar reservas se hacía con los
 * procedimientos almacenados de gestor_hotel.sql. En el Producto 4 se
 * hace con JPA, como indicó el consultor (27/11): se valora el ORM, no los
 * procedimientos. Las comprobaciones de los procedimientos se hacen aquí,
 * dentro de una transacción JPA y con los mismos mensajes de error:
 * - crear: cliente y hotel registrados, habitaciones del hotel, capacidad
 *   y disponibilidad, y después persist;
 * - cancelar: la regla del modelo (Reserva.cancelar) y el cambio de estado
 *   se guarda solo al confirmar la transacción (dirty checking);
 * - finalizar: un UPDATE masivo en JPQL;
 * - modificar: disponibilidad sin contar la propia reserva y merge.
 *
 * Concurrencia: igual que el FOR UPDATE de los procedimientos, las
 * habitaciones (o la reserva) se bloquean con LockModeType.PESSIMISTIC_WRITE
 * hasta el commit o el rollback. Si dos usuarios reservan la misma habitación
 * a la vez, el segundo espera y después la encuentra ocupada.
 *
 * Las consultas cargan las habitaciones con JOIN FETCH: la relación es
 * perezosa y el EntityManager se cierra al terminar cada método.
 *
 * Creada con ayuda de IA (Claude) en el Producto 4.
 */
public class ReservaDAOJpa implements ReservaDAO {

    /** Parte común de las consultas: la reserva con sus habitaciones (el cliente y el hotel son EAGER). */
    private static final String CONSULTA =
            "SELECT DISTINCT r FROM Reserva r LEFT JOIN FETCH r.habitaciones";
    /** Orden de todas las listas, como en JDBC: por fecha de entrada y, si coincide, por id. */
    private static final String ORDEN = " ORDER BY r.fechaEntrada, r.id";

    /** Habitaciones de la lista que son del hotel; se bloquean hasta el final de la transacción. */
    private static final String HABITACIONES_DEL_HOTEL =
            "SELECT h FROM Habitacion h WHERE h.hotel.id = :idHotel AND h.id IN :ids";

    /**
     * Número más bajo de las habitaciones de la lista ocupadas en esas fechas
     * por otra reserva no cancelada (null si todas están libres). Es la
     * condición de solapamiento de crear_reserva y de HabitacionDAOJpa.
     */
    private static final String PRIMERA_OCUPADA =
            "SELECT MIN(h.numero) FROM Reserva r JOIN r.habitaciones h"
                    + " WHERE h.id IN :ids"
                    + " AND r.id <> :idReserva"
                    + " AND r.estado <> :cancelada"
                    + " AND r.fechaSalida > :entrada"
                    + " AND r.fechaEntrada < :salida";

    private static final String FINALIZAR =
            "UPDATE Reserva r SET r.estado = :finalizada"
                    + " WHERE r.estado = :confirmada AND r.fechaSalida < :hoy";

    // ---------- Operaciones con transacción ----------

    @Override
    public int insertar(Reserva reserva) throws DatosInvalidosException,
            ElementoNoEncontradoException, HabitacionNoDisponibleException, PersistenciaException {
        try (EntityManager em = GestorJPA.crearEntityManager()) {
            EntityTransaction transaccion = em.getTransaction();
            try {
                transaccion.begin();

                // 1. Cliente y hotel registrados (los mismos mensajes que crear_reserva)
                if (em.find(Cliente.class, reserva.getCliente().getId()) == null) {
                    throw new ElementoNoEncontradoException("El cliente de la reserva no está registrado.");
                }
                if (em.find(Hotel.class, reserva.getHotel().getId()) == null) {
                    throw new ElementoNoEncontradoException("El hotel de la reserva no está registrado.");
                }

                // 2. Habitaciones del hotel y capacidad, con las habitaciones bloqueadas
                List<Integer> ids = idsDe(reserva.getHabitaciones());
                List<Habitacion> delHotel = bloquearHabitaciones(em, reserva.getHotel().getId(), ids);
                if (delHotel.size() != ids.size()) {
                    throw new DatosInvalidosException(
                            "Alguna habitación no existe o no pertenece al hotel de la reserva.");
                }
                int capacidad = 0;
                for (Habitacion habitacion : delHotel) {
                    capacidad += habitacion.getCapacidad();
                }
                if (reserva.getNumPersonas() > capacidad) {
                    throw new DatosInvalidosException("Las habitaciones elegidas admiten " + capacidad
                            + " personas y la reserva es para " + reserva.getNumPersonas() + ".");
                }

                // 3. Disponibilidad (0: es una reserva nueva, no hay ninguna que excluir)
                comprobarLibres(em, ids, 0, reserva.getFechaEntrada(), reserva.getFechaSalida());

                // 4. Un solo persist: INSERT en reserva y en reserva_habitacion
                em.persist(reserva);
                transaccion.commit();
                return reserva.getId();

            } catch (DatosInvalidosException | ElementoNoEncontradoException
                     | HabitacionNoDisponibleException e) {
                // Regla incumplida: se deshace la transacción y se libera el bloqueo
                ErroresJPA.deshacer(transaccion);
                throw e;
            } catch (PersistenceException e) {
                ErroresJPA.deshacer(transaccion);
                throw ErroresJPA.persistencia("guardar la reserva", e);
            }
        }
    }

    @Override
    public void cancelar(int id) throws ElementoNoEncontradoException,
            OperacionNoPermitidaException, PersistenciaException {
        try (EntityManager em = GestorJPA.crearEntityManager()) {
            EntityTransaction transaccion = em.getTransaction();
            try {
                transaccion.begin();
                // Se lee la reserva bloqueándola (SELECT ... FOR UPDATE), como cancelar_reserva
                Reserva reserva = em.find(Reserva.class, id, LockModeType.PESSIMISTIC_WRITE);
                if (reserva == null) {
                    throw new ElementoNoEncontradoException(
                            "No se ha encontrado una reserva con ID " + id + ".");
                }
                // La regla está en el modelo: no se cancela una reserva cancelada o finalizada
                reserva.cancelar();
                // No hace falta ningún UPDATE: la reserva está gestionada por el
                // EntityManager y JPA guarda el cambio de estado al hacer commit
                transaccion.commit();

            } catch (ElementoNoEncontradoException | OperacionNoPermitidaException e) {
                ErroresJPA.deshacer(transaccion);
                throw e;
            } catch (PersistenceException e) {
                ErroresJPA.deshacer(transaccion);
                throw ErroresJPA.persistencia("cancelar la reserva", e);
            }
        }
    }

    @Override
    public int finalizarPasadas() throws PersistenciaException {
        try (EntityManager em = GestorJPA.crearEntityManager()) {
            EntityTransaction transaccion = em.getTransaction();
            try {
                transaccion.begin();
                // UPDATE masivo en JPQL: una sola sentencia para todas las reservas,
                // sin cargarlas en memoria. Devuelve las filas cambiadas, como el
                // parámetro de salida de finalizar_reservas.
                int finalizadas = em.createQuery(FINALIZAR)
                        .setParameter("finalizada", EstadoReserva.FINALIZADA)
                        .setParameter("confirmada", EstadoReserva.CONFIRMADA)
                        .setParameter("hoy", LocalDate.now())
                        .executeUpdate();
                transaccion.commit();
                return finalizadas;

            } catch (PersistenceException e) {
                ErroresJPA.deshacer(transaccion);
                throw ErroresJPA.persistencia("finalizar las reservas pasadas", e);
            }
        }
    }

    @Override
    public void modificar(Reserva reserva) throws ElementoNoEncontradoException,
            HabitacionNoDisponibleException, PersistenciaException {
        try (EntityManager em = GestorJPA.crearEntityManager()) {
            EntityTransaction transaccion = em.getTransaction();
            try {
                transaccion.begin();
                // 1. Bloquear la reserva, para que nadie la cancele o modifique a la vez
                if (em.find(Reserva.class, reserva.getId(), LockModeType.PESSIMISTIC_WRITE) == null) {
                    throw new ElementoNoEncontradoException(
                            "No se ha encontrado una reserva con ID " + reserva.getId() + ".");
                }
                // 2. Bloquear las nuevas habitaciones y comprobar que están libres
                //    sin contar la propia reserva (si no, alargarla daría error)
                List<Integer> ids = idsDe(reserva.getHabitaciones());
                bloquearHabitaciones(em, reserva.getHotel().getId(), ids);
                comprobarLibres(em, ids, reserva.getId(),
                        reserva.getFechaEntrada(), reserva.getFechaSalida());

                // 3. merge copia los datos del objeto modificado en Datos sobre la
                //    reserva gestionada; al hacer commit, JPA hace el UPDATE de la
                //    reserva y cambia las filas de reserva_habitacion
                em.merge(reserva);
                transaccion.commit();

            } catch (ElementoNoEncontradoException | HabitacionNoDisponibleException e) {
                ErroresJPA.deshacer(transaccion);
                throw e;
            } catch (PersistenceException e) {
                ErroresJPA.deshacer(transaccion);
                throw ErroresJPA.persistencia("modificar la reserva", e);
            }
        }
    }

    // ---------- Consultas ----------

    @Override
    public Reserva buscarPorId(int id) throws ElementoNoEncontradoException, PersistenciaException {
        List<Reserva> encontradas = consultar(CONSULTA + " WHERE r.id = :valor", id);
        if (encontradas.isEmpty()) {
            throw new ElementoNoEncontradoException(
                    "No se ha encontrado una reserva con ID " + id + ".");
        }
        return encontradas.get(0);
    }

    @Override
    public List<Reserva> listar() throws PersistenciaException {
        return consultar(CONSULTA + ORDEN, null);
    }

    @Override
    public List<Reserva> buscarPorCliente(int idCliente) throws PersistenciaException {
        return consultar(CONSULTA + " WHERE r.cliente.id = :valor" + ORDEN, idCliente);
    }

    @Override
    public List<Reserva> buscarPorHotel(int idHotel) throws PersistenciaException {
        return consultar(CONSULTA + " WHERE r.hotel.id = :valor" + ORDEN, idHotel);
    }

    @Override
    public List<Reserva> buscarPorFechaEntrada(LocalDate fecha) throws PersistenciaException {
        return consultar(CONSULTA + " WHERE r.fechaEntrada = :valor" + ORDEN, fecha);
    }

    @Override
    public List<Reserva> buscarPorFechaSalida(LocalDate fecha) throws PersistenciaException {
        return consultar(CONSULTA + " WHERE r.fechaSalida = :valor" + ORDEN, fecha);
    }

    @Override
    public List<Reserva> buscarPorEstado(EstadoReserva estado) throws PersistenciaException {
        // Se pasa el enum, no su nombre: @Enumerated(STRING) hace la conversión
        return consultar(CONSULTA + " WHERE r.estado = :valor" + ORDEN, estado);
    }

    // ---------- Métodos auxiliares ----------

    /**
     * Ejecuta una consulta de reservas con un parámetro :valor (o ninguno si
     * es null). DISTINCT evita que una reserva salga repetida una vez por
     * cada habitación del JOIN FETCH.
     */
    private List<Reserva> consultar(String jpql, Object valor) throws PersistenciaException {
        try (EntityManager em = GestorJPA.crearEntityManager()) {
            var consulta = em.createQuery(jpql, Reserva.class);
            if (valor != null) {
                consulta.setParameter("valor", valor);
            }
            return consulta.getResultList();
        } catch (PersistenceException e) {
            throw ErroresJPA.persistencia("consultar las reservas", e);
        }
    }

    /** Lee y bloquea (PESSIMISTIC_WRITE) las habitaciones de la lista que son del hotel. */
    private static List<Habitacion> bloquearHabitaciones(EntityManager em, int idHotel, List<Integer> ids) {
        return em.createQuery(HABITACIONES_DEL_HOTEL, Habitacion.class)
                .setParameter("idHotel", idHotel)
                .setParameter("ids", ids)
                .setLockMode(LockModeType.PESSIMISTIC_WRITE)
                .getResultList();
    }

    /**
     * Lanza HabitacionNoDisponibleException si alguna habitación está ocupada
     * en esas fechas por otra reserva no cancelada distinta de idReserva.
     */
    private static void comprobarLibres(EntityManager em, List<Integer> ids, int idReserva,
                                        LocalDate entrada, LocalDate salida)
            throws HabitacionNoDisponibleException {
        Integer ocupada = em.createQuery(PRIMERA_OCUPADA, Integer.class)
                .setParameter("ids", ids)
                .setParameter("idReserva", idReserva)
                .setParameter("cancelada", EstadoReserva.CANCELADA)
                .setParameter("entrada", entrada)
                .setParameter("salida", salida)
                .getSingleResult();
        if (ocupada != null) {
            throw new HabitacionNoDisponibleException("La habitación " + ocupada
                    + " ya está reservada en esas fechas.");
        }
    }

    private static List<Integer> idsDe(List<Habitacion> habitaciones) {
        List<Integer> ids = new ArrayList<>();
        for (Habitacion habitacion : habitaciones) {
            ids.add(habitacion.getId());
        }
        return ids;
    }
}
