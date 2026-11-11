package com.databuilders.hoteles.modelo.dao.jdbc;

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
import com.databuilders.hoteles.modelo.dao.ConexionBD;
import com.databuilders.hoteles.modelo.dao.ReservaDAO;

import java.math.BigDecimal;
import java.sql.CallableStatement;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Types;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.StringJoiner;

/**
 * Implementación JDBC de ReservaDAO.
 *
 * Usa las tres técnicas de la persistencia del Producto 3:
 * - Procedimientos almacenados (CallableStatement) para crear, cancelar y
 *   finalizar: crear_reserva y cancelar_reserva de gestor_hotel.sql hacen
 *   sus comprobaciones y su propia transacción dentro de MySQL;
 *   finalizar_reservas pasa a FINALIZADA las reservas ya terminadas.
 * - Transacción JDBC para modificar: actualiza la reserva y cambia sus
 *   habitaciones (borrar las anteriores e insertar las nuevas) en una sola
 *   unidad: o se guarda todo o nada.
 * - PreparedStatement para todas las consultas.
 *
 * Las reservas se leen con su cliente y su hotel (JOIN) y con sus
 * habitaciones (una consulta más por reserva, con la misma conexión).
 *
 * Creada con ayuda de IA (Claude) en el Producto 3.
 */
public class ReservaDAOJdbc implements ReservaDAO {

    private static final String CREAR = "{CALL crear_reserva(?, ?, ?, ?, ?, ?, ?, ?)}";
    private static final String CANCELAR = "{CALL cancelar_reserva(?)}";
    private static final String FINALIZAR = "{CALL finalizar_reservas(?)}";

    private static final String BLOQUEAR_RESERVA =
            "SELECT id FROM reserva WHERE id = ? FOR UPDATE";
    private static final String ACTUALIZAR =
            "UPDATE reserva SET fecha_entrada = ?, fecha_salida = ?, num_personas = ?, importe = ?"
                    + " WHERE id = ?";
    private static final String BORRAR_HABITACIONES =
            "DELETE FROM reserva_habitacion WHERE reserva_id = ?";
    private static final String INSERTAR_HABITACION =
            "INSERT INTO reserva_habitacion (reserva_id, habitacion_id) VALUES (?, ?)";

    /** Parte común de las consultas: la reserva con los datos de su cliente y su hotel. */
    private static final String COLUMNAS =
            "SELECT r.id, r.fecha_entrada, r.fecha_salida, r.num_personas, r.importe, r.estado,"
                    + " c.id AS cliente_id, c.nombre AS cliente_nombre,"
                    + " c.apellidos AS cliente_apellidos, c.email AS cliente_email,"
                    + " h.id AS hotel_id, h.nombre AS hotel_nombre, h.ciudad AS hotel_ciudad"
                    + " FROM reserva r"
                    + " JOIN cliente c ON c.id = r.cliente_id"
                    + " JOIN hotel h ON h.id = r.hotel_id";
    /** Orden de todas las listas: por fecha de entrada y, si coincide, por id. */
    private static final String ORDEN = " ORDER BY r.fecha_entrada, r.id";

    /** Para leer las habitaciones de cada reserva (HabitacionDAOJdbc.listarPorReserva). */
    private final HabitacionDAOJdbc habitacionDAO = new HabitacionDAOJdbc();

    // ---------- Procedimientos almacenados ----------

    @Override
    public int insertar(Reserva reserva) throws DatosInvalidosException,
            ElementoNoEncontradoException, HabitacionNoDisponibleException, PersistenciaException {
        try (Connection conexion = ConexionBD.obtenerConexion();
             CallableStatement llamada = conexion.prepareCall(CREAR)) {

            llamada.setInt(1, reserva.getCliente().getId());
            llamada.setInt(2, reserva.getHotel().getId());
            llamada.setObject(3, reserva.getFechaEntrada());
            llamada.setObject(4, reserva.getFechaSalida());
            llamada.setInt(5, reserva.getNumPersonas());
            llamada.setBigDecimal(6, BigDecimal.valueOf(reserva.getImporte()));
            llamada.setString(7, idsEnJson(reserva.getHabitaciones()));
            // Parámetro de salida: el id que MySQL ha generado para la reserva
            llamada.registerOutParameter(8, Types.INTEGER);

            llamada.execute();
            return llamada.getInt(8);

        } catch (SQLException e) {
            switch (ErroresSQL.codigo(e)) {
                case ErroresSQL.DATOS_INVALIDOS -> throw new DatosInvalidosException(ErroresSQL.mensaje(e));
                case ErroresSQL.NO_ENCONTRADO -> throw new ElementoNoEncontradoException(ErroresSQL.mensaje(e));
                case ErroresSQL.HABITACION_OCUPADA -> throw new HabitacionNoDisponibleException(ErroresSQL.mensaje(e));
                default -> throw ErroresSQL.persistencia("guardar la reserva", e);
            }
        }
    }

    @Override
    public void cancelar(int id) throws ElementoNoEncontradoException,
            OperacionNoPermitidaException, PersistenciaException {
        try (Connection conexion = ConexionBD.obtenerConexion();
             CallableStatement llamada = conexion.prepareCall(CANCELAR)) {

            llamada.setInt(1, id);
            llamada.execute();

        } catch (SQLException e) {
            switch (ErroresSQL.codigo(e)) {
                case ErroresSQL.NO_ENCONTRADO -> throw new ElementoNoEncontradoException(ErroresSQL.mensaje(e));
                case ErroresSQL.OPERACION_NO_PERMITIDA -> throw new OperacionNoPermitidaException(ErroresSQL.mensaje(e));
                default -> throw ErroresSQL.persistencia("cancelar la reserva", e);
            }
        }
    }

    @Override
    public int finalizarPasadas() throws PersistenciaException {
        try (Connection conexion = ConexionBD.obtenerConexion();
             CallableStatement llamada = conexion.prepareCall(FINALIZAR)) {

            // Parámetro de salida: número de reservas finalizadas
            llamada.registerOutParameter(1, Types.INTEGER);
            llamada.execute();
            return llamada.getInt(1);

        } catch (SQLException e) {
            throw ErroresSQL.persistencia("finalizar las reservas pasadas", e);
        }
    }

    // ---------- Transacción JDBC ----------

    @Override
    public void modificar(Reserva reserva) throws ElementoNoEncontradoException,
            HabitacionNoDisponibleException, PersistenciaException {
        try (Connection conexion = ConexionBD.obtenerConexion()) {
            conexion.setAutoCommit(false);
            try {
                bloquearReserva(conexion, reserva.getId());
                comprobarDisponibilidad(conexion, reserva);
                actualizarReserva(conexion, reserva);
                cambiarHabitaciones(conexion, reserva);
                conexion.commit();
            } catch (SQLException | ElementoNoEncontradoException
                     | HabitacionNoDisponibleException e) {
                // Cualquier fallo deshace todos los cambios de la transacción
                conexion.rollback();
                throw e;
            }

        } catch (SQLException e) {
            throw ErroresSQL.persistencia("modificar la reserva", e);
        }
    }

    /**
     * Bloquea la fila de la reserva hasta el final de la transacción
     * (FOR UPDATE), para que nadie la cancele o la modifique a la vez.
     */
    private void bloquearReserva(Connection conexion, int id)
            throws SQLException, ElementoNoEncontradoException {
        try (PreparedStatement sentencia = conexion.prepareStatement(BLOQUEAR_RESERVA)) {
            sentencia.setInt(1, id);
            try (ResultSet fila = sentencia.executeQuery()) {
                if (!fila.next()) {
                    throw new ElementoNoEncontradoException(
                            "No se ha encontrado una reserva con ID " + id + ".");
                }
            }
        }
    }

    /**
     * Comprueba que ninguna de las nuevas habitaciones esté ocupada en las
     * nuevas fechas por OTRA reserva no cancelada (la propia reserva no
     * cuenta: si no, alargarla en la misma habitación daría error).
     *
     * El número de ? del IN depende de cuántas habitaciones haya; se generan
     * solo los ?, nunca se pegan valores en el SQL.
     */
    private void comprobarDisponibilidad(Connection conexion, Reserva reserva)
            throws SQLException, HabitacionNoDisponibleException {
        List<Habitacion> habitaciones = reserva.getHabitaciones();
        StringJoiner marcas = new StringJoiner(", ", "(", ")");
        habitaciones.forEach(h -> marcas.add("?"));

        String sql = "SELECT MIN(h.numero) FROM reserva_habitacion rh"
                + " JOIN reserva r ON r.id = rh.reserva_id"
                + " JOIN habitacion h ON h.id = rh.habitacion_id"
                + " WHERE rh.habitacion_id IN " + marcas
                + " AND r.id <> ? AND r.estado <> 'CANCELADA'"
                + " AND ? < r.fecha_salida AND ? > r.fecha_entrada";

        try (PreparedStatement sentencia = conexion.prepareStatement(sql)) {
            int i = 1;
            for (Habitacion habitacion : habitaciones) {
                sentencia.setInt(i++, habitacion.getId());
            }
            sentencia.setInt(i++, reserva.getId());
            sentencia.setObject(i++, reserva.getFechaEntrada());
            sentencia.setObject(i, reserva.getFechaSalida());

            try (ResultSet fila = sentencia.executeQuery()) {
                fila.next();
                int ocupada = fila.getInt(1);
                if (!fila.wasNull()) {
                    throw new HabitacionNoDisponibleException("La habitación " + ocupada
                            + " ya está reservada en esas fechas.");
                }
            }
        }
    }

    private void actualizarReserva(Connection conexion, Reserva reserva) throws SQLException {
        try (PreparedStatement sentencia = conexion.prepareStatement(ACTUALIZAR)) {
            sentencia.setObject(1, reserva.getFechaEntrada());
            sentencia.setObject(2, reserva.getFechaSalida());
            sentencia.setInt(3, reserva.getNumPersonas());
            sentencia.setBigDecimal(4, BigDecimal.valueOf(reserva.getImporte()));
            sentencia.setInt(5, reserva.getId());
            sentencia.executeUpdate();
        }
    }

    /**
     * Sustituye las habitaciones de la reserva: borra las anteriores e inserta
     * las nuevas. Los INSERT se envían juntos en un lote (addBatch), en un
     * solo viaje a la base de datos.
     */
    private void cambiarHabitaciones(Connection conexion, Reserva reserva) throws SQLException {
        try (PreparedStatement borrar = conexion.prepareStatement(BORRAR_HABITACIONES)) {
            borrar.setInt(1, reserva.getId());
            borrar.executeUpdate();
        }
        try (PreparedStatement insertar = conexion.prepareStatement(INSERTAR_HABITACION)) {
            for (Habitacion habitacion : reserva.getHabitaciones()) {
                insertar.setInt(1, reserva.getId());
                insertar.setInt(2, habitacion.getId());
                insertar.addBatch();
            }
            insertar.executeBatch();
        }
    }

    // ---------- Consultas ----------

    @Override
    public Reserva buscarPorId(int id) throws ElementoNoEncontradoException, PersistenciaException {
        List<Reserva> encontradas = consultar(COLUMNAS + " WHERE r.id = ?", id);
        if (encontradas.isEmpty()) {
            throw new ElementoNoEncontradoException(
                    "No se ha encontrado una reserva con ID " + id + ".");
        }
        return encontradas.get(0);
    }

    @Override
    public List<Reserva> listar() throws PersistenciaException {
        return consultar(COLUMNAS + ORDEN);
    }

    @Override
    public List<Reserva> buscarPorCliente(int idCliente) throws PersistenciaException {
        return consultar(COLUMNAS + " WHERE r.cliente_id = ?" + ORDEN, idCliente);
    }

    @Override
    public List<Reserva> buscarPorHotel(int idHotel) throws PersistenciaException {
        return consultar(COLUMNAS + " WHERE r.hotel_id = ?" + ORDEN, idHotel);
    }

    @Override
    public List<Reserva> buscarPorFechaEntrada(LocalDate fecha) throws PersistenciaException {
        return consultar(COLUMNAS + " WHERE r.fecha_entrada = ?" + ORDEN, fecha);
    }

    @Override
    public List<Reserva> buscarPorFechaSalida(LocalDate fecha) throws PersistenciaException {
        return consultar(COLUMNAS + " WHERE r.fecha_salida = ?" + ORDEN, fecha);
    }

    @Override
    public List<Reserva> buscarPorEstado(EstadoReserva estado) throws PersistenciaException {
        // El enumerado de Java y el ENUM de la tabla usan los mismos nombres
        return consultar(COLUMNAS + " WHERE r.estado = ?" + ORDEN, estado.name());
    }

    // ---------- Métodos auxiliares ----------

    /**
     * Ejecuta un SELECT de reservas y crea cada Reserva con su cliente, su
     * hotel y sus habitaciones, todo con la misma conexión.
     */
    private List<Reserva> consultar(String sql, Object... parametros) throws PersistenciaException {
        try (Connection conexion = ConexionBD.obtenerConexion();
             PreparedStatement sentencia = conexion.prepareStatement(sql)) {

            for (int i = 0; i < parametros.length; i++) {
                sentencia.setObject(i + 1, parametros[i]);
            }

            List<Reserva> reservas = new ArrayList<>();
            try (ResultSet fila = sentencia.executeQuery()) {
                while (fila.next()) {
                    reservas.add(aReserva(conexion, fila));
                }
            }
            return reservas;

        } catch (SQLException e) {
            throw ErroresSQL.persistencia("consultar las reservas", e);
        }
    }

    /** Crea una Reserva con los datos de la fila actual. */
    private Reserva aReserva(Connection conexion, ResultSet fila)
            throws SQLException, PersistenciaException {
        int id = fila.getInt("id");
        try {
            Cliente cliente = new Cliente(fila.getInt("cliente_id"), fila.getString("cliente_nombre"),
                    fila.getString("cliente_apellidos"), fila.getString("cliente_email"));
            Hotel hotel = new Hotel(fila.getInt("hotel_id"), fila.getString("hotel_nombre"),
                    fila.getString("hotel_ciudad"));
            List<Habitacion> habitaciones = habitacionDAO.listarPorReserva(conexion, id);

            return new Reserva(id,
                    fila.getObject("fecha_entrada", LocalDate.class),
                    fila.getObject("fecha_salida", LocalDate.class),
                    fila.getInt("num_personas"),
                    fila.getBigDecimal("importe").doubleValue(),
                    EstadoReserva.valueOf(fila.getString("estado")),
                    cliente, hotel, habitaciones);

        } catch (DatosInvalidosException e) {
            throw new PersistenciaException("La reserva con ID " + id
                    + " tiene datos incorrectos en la base de datos: " + e.getMessage(), e);
        }
    }

    /** Ids de las habitaciones como array JSON ("[3,7]"), el formato que espera crear_reserva. */
    private static String idsEnJson(List<Habitacion> habitaciones) {
        StringJoiner json = new StringJoiner(",", "[", "]");
        for (Habitacion habitacion : habitaciones) {
            json.add(String.valueOf(habitacion.getId()));
        }
        return json.toString();
    }
}
