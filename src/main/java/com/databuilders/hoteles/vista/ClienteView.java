
package com.databuilders.hoteles.vista;

import com.databuilders.hoteles.controlador.ClienteController;
import com.databuilders.hoteles.excepciones.GestionHotelesException;

/**
 * Vista encargada de mostrar el menú y las operaciones de clientes.
 *
 * Submenú procedente de VistaConsola del Producto 2, añadido con ayuda de
 * IA (Claude).
 */
public class ClienteView {

    private final ClienteController controlador;
    private final Consola consola;

    public ClienteView(ClienteController controlador, Consola consola) {
        this.controlador = controlador;
        this.consola = consola;
    }

    public void mostrarMenu() {
        int opcion;

        do {
            System.out.println("\n----- CLIENTES -----");
            System.out.println("1. Listar clientes");
            System.out.println("2. Buscar cliente por nombre o apellido");
            System.out.println("3. Añadir cliente");
            System.out.println("4. Modificar cliente");
            System.out.println("5. Eliminar cliente");
            System.out.println("6. Consultar reservas de un cliente");
            System.out.println("0. Volver");

            opcion = consola.leerEntero("Selecciona una opción: ");

            try {
                switch (opcion) {
                    case 1 -> consola.mostrarLista(
                            "Clientes registrados",
                            controlador.listarClientes());

                    case 2 -> {
                        String texto = consola.leerTexto("Nombre o apellido a buscar: ");
                        consola.mostrarLista("Clientes encontrados",
                                controlador.buscarClientesPorNombre(texto));
                    }

                    case 3 -> altaCliente();

                    case 4 -> modificarCliente();

                    case 5 -> eliminarCliente();

                    case 6 -> {
                        int id = consola.leerEntero("ID del cliente: ");
                        consola.mostrarLista("Reservas del cliente",
                                controlador.consultarReservasCliente(id));
                    }

                    case 0 -> { }

                    default -> System.out.println("Opción no válida.");
                }

            } catch (GestionHotelesException e) {
                consola.mostrarError(e);
            }

        } while (opcion != 0);
    }

    private void altaCliente() throws GestionHotelesException {
        // El id ya no se pide: lo genera la base de datos y se muestra al final
        String nombre = consola.leerTexto("Nombre: ");
        String apellidos = consola.leerTexto("Apellidos: ");
        String email = consola.leerTexto("Email: ");

        int id = controlador.altaCliente(nombre, apellidos, email);

        System.out.println("Cliente añadido correctamente con ID " + id + ".");
    }

    private void modificarCliente() throws GestionHotelesException {
        int id = consola.leerEntero("ID del cliente a modificar: ");

        consola.mostrarLista("Cliente actual", controlador.buscarClientePorId(id));

        String nombre = consola.leerTexto("Nuevo nombre: ");
        String apellidos = consola.leerTexto("Nuevos apellidos: ");
        String email = consola.leerTexto("Nuevo email: ");

        controlador.modificarCliente(id, nombre, apellidos, email);

        System.out.println("Cliente modificado correctamente.");
    }

    private void eliminarCliente() throws GestionHotelesException {
        int id = consola.leerEntero("ID del cliente a eliminar: ");

        consola.mostrarLista("Cliente a eliminar", controlador.buscarClientePorId(id));

        if (consola.leerSiNo("¿Seguro que quieres eliminarlo? (s/n): ")) {
            controlador.eliminarCliente(id);
            System.out.println("Cliente eliminado correctamente.");
        } else {
            System.out.println("Operación cancelada.");
        }
    }
}
