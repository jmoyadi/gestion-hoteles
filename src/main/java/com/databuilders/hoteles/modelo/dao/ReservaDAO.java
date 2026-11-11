package com.databuilders.hoteles.modelo.dao;

import com.databuilders.hoteles.excepciones.DatosInvalidosException;
import com.databuilders.hoteles.excepciones.ElementoNoEncontradoException;
import com.databuilders.hoteles.excepciones.HabitacionNoDisponibleException;
import com.databuilders.hoteles.excepciones.OperacionNoPermitidaException;
import com.databuilders.hoteles.excepciones.PersistenciaException;
import com.databuilders.hoteles.modelo.EstadoReserva;
import com.databuilders.hoteles.modelo.Reserva;

import java.time.LocalDate;
import java.util.List;

/**
 * Operaciones de persistencia de las reservas (patrón DAO).
 *
 * Las reservas que devuelve llevan su cliente, su hotel y sus habitaciones,
 * porque Reserva no tiene sentido sin ellos (los necesita para mostrarse y
 * para calcular el importe). Todas las listas salen ordenadas por fecha de
 * entrada y, si coincide, por id, como pedía el caso práctico.
 *
 * Interfaz diseñada con ayuda de IA (Claude) en el Producto 3.
 */
public interface ReservaDAO {

    /**
     * Guarda una reserva nueva con sus habitaciones (todo o nada).
     *
     * @return el id que ha generado la base de datos
     * @throws DatosInvalidosException         si los datos no cumplen las reglas de la reserva
     * @throws ElementoNoEncontradoException   si el cliente o el hotel no existen
     * @throws HabitacionNoDisponibleException si alguna habitación está ocupada en esas fechas
     */
    int insertar(Reserva reserva) throws DatosInvalidosException, ElementoNoEncontradoException,
            HabitacionNoDisponibleException, PersistenciaException;

    /**
     * Cambia una reserva confirmada a cancelada.
     *
     * @throws ElementoNoEncontradoException si no hay ninguna reserva con ese id
     * @throws OperacionNoPermitidaException si ya estaba cancelada o finalizada
     */
    void cancelar(int id) throws ElementoNoEncontradoException,
            OperacionNoPermitidaException, PersistenciaException;

    /**
     * Pasa a FINALIZADA todas las reservas confirmadas cuya fecha de salida
     * ya ha pasado.
     *
     * @return cuántas reservas se han finalizado
     */
    int finalizarPasadas() throws PersistenciaException;

    /**
     * Guarda las nuevas fechas, personas, importe y habitaciones de una reserva
     * (todo o nada). Comprueba que las habitaciones estén libres sin contar
     * la propia reserva.
     *
     * @throws ElementoNoEncontradoException   si no hay ninguna reserva con ese id
     * @throws HabitacionNoDisponibleException si alguna habitación está ocupada en esas fechas
     */
    void modificar(Reserva reserva) throws ElementoNoEncontradoException,
            HabitacionNoDisponibleException, PersistenciaException;

    /** @throws ElementoNoEncontradoException si no hay ninguna reserva con ese id */
    Reserva buscarPorId(int id) throws ElementoNoEncontradoException, PersistenciaException;

    List<Reserva> listar() throws PersistenciaException;

    List<Reserva> buscarPorCliente(int idCliente) throws PersistenciaException;

    List<Reserva> buscarPorHotel(int idHotel) throws PersistenciaException;

    List<Reserva> buscarPorFechaEntrada(LocalDate fecha) throws PersistenciaException;

    List<Reserva> buscarPorFechaSalida(LocalDate fecha) throws PersistenciaException;

    List<Reserva> buscarPorEstado(EstadoReserva estado) throws PersistenciaException;
}
