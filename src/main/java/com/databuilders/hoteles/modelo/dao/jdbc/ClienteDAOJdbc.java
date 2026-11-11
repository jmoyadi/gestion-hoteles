package com.databuilders.hoteles.modelo.dao.jdbc;

import com.databuilders.hoteles.excepciones.DatosInvalidosException;
import com.databuilders.hoteles.excepciones.ElementoDuplicadoException;
import com.databuilders.hoteles.excepciones.ElementoNoEncontradoException;
import com.databuilders.hoteles.excepciones.OperacionNoPermitidaException;
import com.databuilders.hoteles.excepciones.PersistenciaException;
import com.databuilders.hoteles.modelo.Cliente;
import com.databuilders.hoteles.modelo.dao.ClienteDAO;
import com.databuilders.hoteles.modelo.dao.ConexionBD;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;

/**
 * Implementación JDBC de ClienteDAO sobre la tabla cliente.
 *
 * - Todas las consultas usan PreparedStatement: los datos del usuario se pasan
 *   como parámetros (?) y nunca se pegan dentro del texto SQL, así que no
 *   pueden cambiar la consulta (inyección SQL).
 * - Cada método abre su propia conexión y la cierra al terminar
 *   (try-with-resources), igual que el PreparedStatement y el ResultSet.
 * - Los errores de MySQL que son reglas de la aplicación se traducen a las
 *   excepciones del proyecto; el resto, a PersistenciaException.
 *
 * Creada con ayuda de IA (Claude) en el Producto 3.
 */
public class ClienteDAOJdbc implements ClienteDAO {

    private static final String INSERTAR =
            "INSERT INTO cliente (nombre, apellidos, email) VALUES (?, ?, ?)";
    private static final String ACTUALIZAR =
            "UPDATE cliente SET nombre = ?, apellidos = ?, email = ? WHERE id = ?";
    private static final String ELIMINAR =
            "DELETE FROM cliente WHERE id = ?";
    private static final String COLUMNAS =
            "SELECT id, nombre, apellidos, email FROM cliente";
    private static final String BUSCAR_POR_ID = COLUMNAS + " WHERE id = ?";
    private static final String LISTAR = COLUMNAS + " ORDER BY id";
    // La ordenación de la tabla (utf8mb4_0900_ai_ci) no distingue mayúsculas
    // ni tildes: "lopez" encuentra a "López".
    private static final String BUSCAR_POR_NOMBRE = COLUMNAS
            + " WHERE nombre LIKE ? OR apellidos LIKE ? ORDER BY id";
    private static final String TIENE_RESERVAS =
            "SELECT EXISTS (SELECT 1 FROM reserva WHERE cliente_id = ?)";

    @Override
    public int insertar(Cliente cliente) throws ElementoDuplicadoException, PersistenciaException {
        try (Connection conexion = ConexionBD.obtenerConexion();
             PreparedStatement sentencia = conexion.prepareStatement(
                     INSERTAR, Statement.RETURN_GENERATED_KEYS)) {

            sentencia.setString(1, cliente.getNombre());
            sentencia.setString(2, cliente.getApellidos());
            sentencia.setString(3, cliente.getEmail());
            sentencia.executeUpdate();

            // Id que ha generado AUTO_INCREMENT para la fila insertada
            try (ResultSet claves = sentencia.getGeneratedKeys()) {
                claves.next();
                return claves.getInt(1);
            }

        } catch (SQLException e) {
            if (e.getErrorCode() == ErroresSQL.CLAVE_DUPLICADA) {
                throw emailRepetido(cliente);
            }
            throw ErroresSQL.persistencia("guardar el cliente", e);
        }
    }

    @Override
    public void actualizar(Cliente cliente) throws ElementoNoEncontradoException,
            ElementoDuplicadoException, PersistenciaException {
        try (Connection conexion = ConexionBD.obtenerConexion();
             PreparedStatement sentencia = conexion.prepareStatement(ACTUALIZAR)) {

            sentencia.setString(1, cliente.getNombre());
            sentencia.setString(2, cliente.getApellidos());
            sentencia.setString(3, cliente.getEmail());
            sentencia.setInt(4, cliente.getId());

            // executeUpdate devuelve cuántas filas coinciden con el WHERE
            if (sentencia.executeUpdate() == 0) {
                throw noEncontrado(cliente.getId());
            }

        } catch (SQLException e) {
            if (e.getErrorCode() == ErroresSQL.CLAVE_DUPLICADA) {
                throw emailRepetido(cliente);
            }
            throw ErroresSQL.persistencia("modificar el cliente", e);
        }
    }

    @Override
    public void eliminar(int id) throws ElementoNoEncontradoException,
            OperacionNoPermitidaException, PersistenciaException {
        try (Connection conexion = ConexionBD.obtenerConexion();
             PreparedStatement sentencia = conexion.prepareStatement(ELIMINAR)) {

            sentencia.setInt(1, id);
            if (sentencia.executeUpdate() == 0) {
                throw noEncontrado(id);
            }

        } catch (SQLException e) {
            // La clave foránea de reserva (ON DELETE RESTRICT) impide borrarlo.
            // Datos ya lo comprueba antes con tieneReservas(); esto es la segunda barrera.
            if (e.getErrorCode() == ErroresSQL.FILA_REFERENCIADA) {
                throw new OperacionNoPermitidaException(
                        "No se puede eliminar el cliente porque tiene reservas registradas.");
            }
            throw ErroresSQL.persistencia("eliminar el cliente", e);
        }
    }

    @Override
    public Cliente buscarPorId(int id) throws ElementoNoEncontradoException, PersistenciaException {
        List<Cliente> encontrados = consultar(BUSCAR_POR_ID, id);
        if (encontrados.isEmpty()) {
            throw noEncontrado(id);
        }
        return encontrados.get(0);
    }

    @Override
    public List<Cliente> listar() throws PersistenciaException {
        return consultar(LISTAR);
    }

    @Override
    public List<Cliente> buscarPorNombre(String texto) throws PersistenciaException {
        String patron = ErroresSQL.patronContiene(texto.trim());
        return consultar(BUSCAR_POR_NOMBRE, patron, patron);
    }

    @Override
    public boolean tieneReservas(int id) throws PersistenciaException {
        try (Connection conexion = ConexionBD.obtenerConexion();
             PreparedStatement sentencia = conexion.prepareStatement(TIENE_RESERVAS)) {

            sentencia.setInt(1, id);
            try (ResultSet resultado = sentencia.executeQuery()) {
                resultado.next();
                return resultado.getBoolean(1);
            }

        } catch (SQLException e) {
            throw ErroresSQL.persistencia("consultar las reservas del cliente", e);
        }
    }

    // ---------- Métodos auxiliares ----------

    /**
     * Ejecuta un SELECT de clientes con los parámetros indicados (en el orden
     * de los ?) y convierte cada fila en un objeto Cliente.
     */
    private List<Cliente> consultar(String sql, Object... parametros) throws PersistenciaException {
        try (Connection conexion = ConexionBD.obtenerConexion();
             PreparedStatement sentencia = conexion.prepareStatement(sql)) {

            for (int i = 0; i < parametros.length; i++) {
                sentencia.setObject(i + 1, parametros[i]);
            }

            List<Cliente> clientes = new ArrayList<>();
            try (ResultSet fila = sentencia.executeQuery()) {
                while (fila.next()) {
                    clientes.add(aCliente(fila));
                }
            }
            return clientes;

        } catch (SQLException e) {
            throw ErroresSQL.persistencia("consultar los clientes", e);
        }
    }

    /**
     * Crea un Cliente con los datos de la fila actual. El constructor vuelve a
     * validar los datos; si la base de datos tuviera alguno incorrecto (por
     * ejemplo, un email mal escrito insertado a mano) se avisa en lugar de
     * crear un objeto inválido.
     */
    private Cliente aCliente(ResultSet fila) throws SQLException, PersistenciaException {
        try {
            return new Cliente(fila.getInt("id"), fila.getString("nombre"),
                    fila.getString("apellidos"), fila.getString("email"));
        } catch (DatosInvalidosException e) {
            throw new PersistenciaException("El cliente con ID " + fila.getInt("id")
                    + " tiene datos incorrectos en la base de datos: " + e.getMessage(), e);
        }
    }

    private static ElementoNoEncontradoException noEncontrado(int id) {
        return new ElementoNoEncontradoException("No existe un cliente con el ID " + id + ".");
    }

    private static ElementoDuplicadoException emailRepetido(Cliente cliente) {
        return new ElementoDuplicadoException("Ya existe un cliente con el email "
                + cliente.getEmail() + ".");
    }
}
