package com.databuilders.hoteles.modelo.dao.jdbc;

import com.databuilders.hoteles.excepciones.DatosInvalidosException;
import com.databuilders.hoteles.excepciones.ElementoNoEncontradoException;
import com.databuilders.hoteles.excepciones.PersistenciaException;
import com.databuilders.hoteles.modelo.Hotel;
import com.databuilders.hoteles.modelo.dao.ConexionBD;
import com.databuilders.hoteles.modelo.dao.HotelDAO;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;

/**
 * Implementación JDBC de HotelDAO sobre la tabla hotel.
 *
 * Sigue el mismo esquema que ClienteDAOJdbc: PreparedStatement con
 * parámetros, una conexión por método cerrada con try-with-resources y
 * traducción de los errores de MySQL a las excepciones del proyecto.
 *
 * Los hoteles se devuelven sin habitaciones (las lee HabitacionDAO y Datos
 * se las añade al hotel cuando hacen falta).
 *
 * Creada con ayuda de IA (Claude) en el Producto 3.
 */
public class HotelDAOJdbc implements HotelDAO {

    private static final String INSERTAR =
            "INSERT INTO hotel (nombre, ciudad) VALUES (?, ?)";
    private static final String COLUMNAS =
            "SELECT id, nombre, ciudad FROM hotel";
    private static final String BUSCAR_POR_ID = COLUMNAS + " WHERE id = ?";
    private static final String LISTAR = COLUMNAS + " ORDER BY id";
    // Igualdad exacta, pero sin distinguir mayúsculas ni tildes por la
    // ordenación de la tabla: "malaga" encuentra "Málaga".
    private static final String BUSCAR_POR_CIUDAD = COLUMNAS + " WHERE ciudad = ? ORDER BY id";

    @Override
    public int insertar(Hotel hotel) throws PersistenciaException {
        try (Connection conexion = ConexionBD.obtenerConexion();
             PreparedStatement sentencia = conexion.prepareStatement(
                     INSERTAR, Statement.RETURN_GENERATED_KEYS)) {

            sentencia.setString(1, hotel.getNombre());
            sentencia.setString(2, hotel.getCiudad());
            sentencia.executeUpdate();

            try (ResultSet claves = sentencia.getGeneratedKeys()) {
                claves.next();
                return claves.getInt(1);
            }

        } catch (SQLException e) {
            throw ErroresSQL.persistencia("guardar el hotel", e);
        }
    }

    @Override
    public Hotel buscarPorId(int id) throws ElementoNoEncontradoException, PersistenciaException {
        List<Hotel> encontrados = consultar(BUSCAR_POR_ID, id);
        if (encontrados.isEmpty()) {
            throw new ElementoNoEncontradoException("No existe un hotel con el ID " + id + ".");
        }
        return encontrados.get(0);
    }

    @Override
    public List<Hotel> listar() throws PersistenciaException {
        return consultar(LISTAR);
    }

    @Override
    public List<Hotel> buscarPorCiudad(String ciudad) throws PersistenciaException {
        return consultar(BUSCAR_POR_CIUDAD, ciudad.trim());
    }

    // ---------- Métodos auxiliares ----------

    /** Ejecuta un SELECT de hoteles y convierte cada fila en un Hotel. */
    private List<Hotel> consultar(String sql, Object... parametros) throws PersistenciaException {
        try (Connection conexion = ConexionBD.obtenerConexion();
             PreparedStatement sentencia = conexion.prepareStatement(sql)) {

            for (int i = 0; i < parametros.length; i++) {
                sentencia.setObject(i + 1, parametros[i]);
            }

            List<Hotel> hoteles = new ArrayList<>();
            try (ResultSet fila = sentencia.executeQuery()) {
                while (fila.next()) {
                    hoteles.add(aHotel(fila));
                }
            }
            return hoteles;

        } catch (SQLException e) {
            throw ErroresSQL.persistencia("consultar los hoteles", e);
        }
    }

    /** Crea un Hotel con los datos de la fila actual (el constructor los valida). */
    private Hotel aHotel(ResultSet fila) throws SQLException, PersistenciaException {
        try {
            return new Hotel(fila.getInt("id"), fila.getString("nombre"), fila.getString("ciudad"));
        } catch (DatosInvalidosException e) {
            throw new PersistenciaException("El hotel con ID " + fila.getInt("id")
                    + " tiene datos incorrectos en la base de datos: " + e.getMessage(), e);
        }
    }
}
