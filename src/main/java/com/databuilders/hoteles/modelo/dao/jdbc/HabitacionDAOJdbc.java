package com.databuilders.hoteles.modelo.dao.jdbc;

import com.databuilders.hoteles.excepciones.DatosInvalidosException;
import com.databuilders.hoteles.excepciones.ElementoDuplicadoException;
import com.databuilders.hoteles.excepciones.ElementoNoEncontradoException;
import com.databuilders.hoteles.excepciones.PersistenciaException;
import com.databuilders.hoteles.modelo.Estandar;
import com.databuilders.hoteles.modelo.Habitacion;
import com.databuilders.hoteles.modelo.Suite;
import com.databuilders.hoteles.modelo.Superior;
import com.databuilders.hoteles.modelo.dao.ConexionBD;
import com.databuilders.hoteles.modelo.dao.HabitacionDAO;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

/**
 * Implementación JDBC de HabitacionDAO.
 *
 * La herencia de Habitacion se guarda con una tabla por clase: la parte
 * común en habitacion y la propia de cada subclase en habitacion_estandar,
 * habitacion_superior o habitacion_suite. Por eso:
 *
 * - Al guardar se hacen dos INSERT dentro de una TRANSACCIÓN JDBC: si el
 *   segundo falla, se deshace el primero (rollback) y no queda una
 *   habitación sin su parte específica.
 * - Al leer se unen las cuatro tablas con LEFT JOIN y la columna tipo dice
 *   qué subclase crear (Estandar, Superior o Suite).
 *
 * Creada con ayuda de IA (Claude) en el Producto 3.
 */
public class HabitacionDAOJdbc implements HabitacionDAO {

    private static final String INSERTAR_HABITACION =
            "INSERT INTO habitacion (numero, capacidad, precio_noche, tipo, hotel_id)"
                    + " VALUES (?, ?, ?, ?, ?)";
    private static final String INSERTAR_ESTANDAR =
            "INSERT INTO habitacion_estandar (habitacion_id, tiene_escritorio, tiene_minibar)"
                    + " VALUES (?, ?, ?)";
    private static final String INSERTAR_SUPERIOR =
            "INSERT INTO habitacion_superior (habitacion_id, tiene_zona_estar, tiene_vistas)"
                    + " VALUES (?, ?, ?)";
    private static final String INSERTAR_SUITE =
            "INSERT INTO habitacion_suite (habitacion_id, tiene_salon_independiente, numero_banos)"
                    + " VALUES (?, ?, ?)";

    /** Parte común de las consultas: la habitación con los datos de su subtabla. */
    private static final String COLUMNAS =
            "SELECT h.id, h.numero, h.capacidad, h.precio_noche, h.tipo,"
                    + " e.tiene_escritorio, e.tiene_minibar,"
                    + " s.tiene_zona_estar, s.tiene_vistas,"
                    + " su.tiene_salon_independiente, su.numero_banos"
                    + " FROM habitacion h"
                    + " LEFT JOIN habitacion_estandar e ON e.habitacion_id = h.id"
                    + " LEFT JOIN habitacion_superior s ON s.habitacion_id = h.id"
                    + " LEFT JOIN habitacion_suite su ON su.habitacion_id = h.id";

    private static final String LISTAR_POR_HOTEL =
            COLUMNAS + " WHERE h.hotel_id = ? ORDER BY h.id";

    private static final String LISTAR_POR_RESERVA = COLUMNAS
            + " JOIN reserva_habitacion rh ON rh.habitacion_id = h.id"
            + " WHERE rh.reserva_id = ? ORDER BY h.id";

    /**
     * Libres = sin ninguna reserva no cancelada que se solape con las fechas.
     * Es la misma condición que Habitacion.estaDisponible() y que el
     * procedimiento crear_reserva: dos estancias se solapan si cada una
     * empieza antes de que acabe la otra.
     */
    private static final String BUSCAR_DISPONIBLES = COLUMNAS
            + " WHERE h.hotel_id = ?"
            + " AND NOT EXISTS (SELECT 1 FROM reserva_habitacion rh"
            + "     JOIN reserva r ON r.id = rh.reserva_id"
            + "     WHERE rh.habitacion_id = h.id"
            + "       AND r.estado <> 'CANCELADA'"
            + "       AND ? < r.fecha_salida AND ? > r.fecha_entrada)"
            + " ORDER BY h.id";

    @Override
    public int insertar(int idHotel, Habitacion habitacion) throws ElementoNoEncontradoException,
            ElementoDuplicadoException, PersistenciaException {
        try (Connection conexion = ConexionBD.obtenerConexion()) {
            // Inicio de la transacción: los cambios no se guardan hasta commit()
            conexion.setAutoCommit(false);
            try {
                int id = insertarParteComun(conexion, idHotel, habitacion);
                insertarParteEspecifica(conexion, id, habitacion);
                conexion.commit();
                return id;
            } catch (SQLException e) {
                // Algo ha fallado: se deshace todo lo hecho en la transacción
                conexion.rollback();
                throw e;
            }

        } catch (SQLException e) {
            if (e.getErrorCode() == ErroresSQL.CLAVE_DUPLICADA) {
                throw new ElementoDuplicadoException("Ya existe la habitación número "
                        + habitacion.getNumero() + " en ese hotel.");
            }
            if (e.getErrorCode() == ErroresSQL.REFERENCIA_INEXISTENTE) {
                throw new ElementoNoEncontradoException("No existe un hotel con el ID " + idHotel + ".");
            }
            throw ErroresSQL.persistencia("guardar la habitación", e);
        }
    }

    @Override
    public List<Habitacion> listarPorHotel(int idHotel) throws PersistenciaException {
        return consultar(LISTAR_POR_HOTEL, idHotel);
    }

    @Override
    public List<Habitacion> buscarDisponibles(int idHotel, LocalDate entrada, LocalDate salida)
            throws PersistenciaException {
        return consultar(BUSCAR_DISPONIBLES, idHotel, entrada, salida);
    }

    /**
     * Habitaciones de una reserva. Visibilidad de paquete: la usa
     * ReservaDAOJdbc con su propia conexión, para no abrir una nueva por
     * cada reserva que lee.
     */
    List<Habitacion> listarPorReserva(Connection conexion, int idReserva)
            throws SQLException, PersistenciaException {
        try (PreparedStatement sentencia = conexion.prepareStatement(LISTAR_POR_RESERVA)) {
            sentencia.setInt(1, idReserva);
            List<Habitacion> habitaciones = new ArrayList<>();
            try (ResultSet fila = sentencia.executeQuery()) {
                while (fila.next()) {
                    habitaciones.add(aHabitacion(fila));
                }
            }
            return habitaciones;
        }
    }

    // ---------- Guardar ----------

    /** INSERT en habitacion. Devuelve el id generado, que necesita la subtabla. */
    private int insertarParteComun(Connection conexion, int idHotel, Habitacion habitacion)
            throws SQLException {
        try (PreparedStatement sentencia = conexion.prepareStatement(
                INSERTAR_HABITACION, Statement.RETURN_GENERATED_KEYS)) {
            sentencia.setInt(1, habitacion.getNumero());
            sentencia.setInt(2, habitacion.getCapacidad());
            // BigDecimal porque la columna es DECIMAL(10,2): así se guarda el
            // valor exacto con dos decimales
            sentencia.setBigDecimal(3, BigDecimal.valueOf(habitacion.getPrecioNoche()));
            sentencia.setString(4, tipoDe(habitacion));
            sentencia.setInt(5, idHotel);
            sentencia.executeUpdate();

            try (ResultSet claves = sentencia.getGeneratedKeys()) {
                claves.next();
                return claves.getInt(1);
            }
        }
    }

    /** INSERT en la subtabla que corresponde a la clase de la habitación. */
    private void insertarParteEspecifica(Connection conexion, int id, Habitacion habitacion)
            throws SQLException {
        if (habitacion instanceof Estandar estandar) {
            try (PreparedStatement sentencia = conexion.prepareStatement(INSERTAR_ESTANDAR)) {
                sentencia.setInt(1, id);
                sentencia.setBoolean(2, estandar.isTieneEscritorio());
                sentencia.setBoolean(3, estandar.isTieneMinibar());
                sentencia.executeUpdate();
            }
        } else if (habitacion instanceof Superior superior) {
            try (PreparedStatement sentencia = conexion.prepareStatement(INSERTAR_SUPERIOR)) {
                sentencia.setInt(1, id);
                sentencia.setBoolean(2, superior.isTieneZonaEstar());
                sentencia.setBoolean(3, superior.isTieneVistas());
                sentencia.executeUpdate();
            }
        } else if (habitacion instanceof Suite suite) {
            try (PreparedStatement sentencia = conexion.prepareStatement(INSERTAR_SUITE)) {
                sentencia.setInt(1, id);
                sentencia.setBoolean(2, suite.isTieneSalonIndependiente());
                sentencia.setInt(3, suite.getNumeroBanos());
                sentencia.executeUpdate();
            }
        }
    }

    /** Valor de la columna tipo para cada subclase. */
    private static String tipoDe(Habitacion habitacion) {
        if (habitacion instanceof Estandar) {
            return "ESTANDAR";
        }
        if (habitacion instanceof Superior) {
            return "SUPERIOR";
        }
        if (habitacion instanceof Suite) {
            return "SUITE";
        }
        throw new IllegalArgumentException("Tipo de habitación desconocido: "
                + habitacion.getClass().getSimpleName());
    }

    // ---------- Leer ----------

    /** Ejecuta un SELECT de habitaciones y crea el objeto de la subclase de cada fila. */
    private List<Habitacion> consultar(String sql, Object... parametros) throws PersistenciaException {
        try (Connection conexion = ConexionBD.obtenerConexion();
             PreparedStatement sentencia = conexion.prepareStatement(sql)) {

            for (int i = 0; i < parametros.length; i++) {
                sentencia.setObject(i + 1, parametros[i]);
            }

            List<Habitacion> habitaciones = new ArrayList<>();
            try (ResultSet fila = sentencia.executeQuery()) {
                while (fila.next()) {
                    habitaciones.add(aHabitacion(fila));
                }
            }
            return habitaciones;

        } catch (SQLException e) {
            throw ErroresSQL.persistencia("consultar las habitaciones", e);
        }
    }

    /** Crea un Estandar, un Superior o una Suite según la columna tipo. */
    private Habitacion aHabitacion(ResultSet fila) throws SQLException, PersistenciaException {
        int id = fila.getInt("id");
        int numero = fila.getInt("numero");
        int capacidad = fila.getInt("capacidad");
        double precio = fila.getBigDecimal("precio_noche").doubleValue();
        String tipo = fila.getString("tipo");

        try {
            return switch (tipo) {
                case "ESTANDAR" -> new Estandar(id, numero, capacidad, precio,
                        fila.getBoolean("tiene_escritorio"), fila.getBoolean("tiene_minibar"));
                case "SUPERIOR" -> new Superior(id, numero, capacidad, precio,
                        fila.getBoolean("tiene_zona_estar"), fila.getBoolean("tiene_vistas"));
                case "SUITE" -> new Suite(id, numero, capacidad, precio,
                        fila.getBoolean("tiene_salon_independiente"), fila.getInt("numero_banos"));
                default -> throw new PersistenciaException("La habitación con ID " + id
                        + " tiene un tipo desconocido: " + tipo + ".", null);
            };
        } catch (DatosInvalidosException e) {
            throw new PersistenciaException("La habitación con ID " + id
                    + " tiene datos incorrectos en la base de datos: " + e.getMessage(), e);
        }
    }
}
