
package com.databuilders.hoteles.controlador;

import com.databuilders.hoteles.excepciones.GestionHotelesException;
import com.databuilders.hoteles.modelo.Cliente;
import com.databuilders.hoteles.modelo.Datos;

import java.util.ArrayList;
import java.util.List;

/**
 * Controlador encargado de gestionar las operaciones de clientes.
 * Actúa como puente entre ClienteView y el modelo.
 *
 * Operaciones procedentes del Controlador del Producto 2, añadidas con
 * ayuda de IA (Claude).
 *
 * Producto 5: se añaden métodos de solo lectura que devuelven filas
 * (FilaCliente) para las tablas de la interfaz gráfica. Los métodos
 * anteriores no cambian y la vista de consola los sigue usando.
 */
public class ClienteController extends ControladorBase {

    public ClienteController(Datos datos) {
        super(datos);
    }

    /** Da de alta un cliente. El id lo genera la base de datos. @return el id generado */
    public int altaCliente(String nombre, String apellidos, String email)
            throws GestionHotelesException {
        return datos.agregarCliente(new Cliente(nombre, apellidos, email));
    }

    public List<String> listarClientes()
            throws GestionHotelesException {
        return aTexto(datos.listarClientes());
    }

    public List<String> buscarClientesPorNombre(String texto)
            throws GestionHotelesException {
        return aTexto(datos.buscarClientesPorNombre(texto));
    }

    public List<String> consultarReservasCliente(int idCliente)
            throws GestionHotelesException {
        return aTexto(datos.consultarReservasCliente(idCliente));
    }

    public List<String> buscarClientePorId(int id)
            throws GestionHotelesException {
        return aTexto(List.of(datos.buscarClientePorId(id)));
    }

    public void modificarCliente(int id, String nombre, String apellidos, String email)
            throws GestionHotelesException {
        datos.modificarCliente(id, nombre, apellidos, email);
    }

    public void eliminarCliente(int id) throws GestionHotelesException {
        datos.eliminarCliente(id);
    }

    // ---------- Consultas para la interfaz gráfica (Producto 5) ----------

    /** Todos los clientes, como filas de tabla. */
    public List<FilaCliente> filasClientes() throws GestionHotelesException {
        return aFilas(datos.listarClientes());
    }

    /** Clientes cuyo nombre o apellidos contienen el texto, como filas de tabla. */
    public List<FilaCliente> filasClientesPorNombre(String texto)
            throws GestionHotelesException {
        return aFilas(datos.buscarClientesPorNombre(texto));
    }

    /** Convierte los clientes del modelo en filas (añadido con ayuda de IA en el P5). */
    private static List<FilaCliente> aFilas(List<Cliente> clientes) {
        List<FilaCliente> filas = new ArrayList<>();
        for (Cliente cliente : clientes) {
            filas.add(new FilaCliente(cliente.getId(), cliente.getNombre(),
                    cliente.getApellidos(), cliente.getEmail(), cliente.getReservas().size()));
        }
        return filas;
    }
}
