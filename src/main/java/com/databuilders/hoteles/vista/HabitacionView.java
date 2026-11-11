
package com.databuilders.hoteles.vista;

import com.databuilders.hoteles.controlador.HabitacionController;
import com.databuilders.hoteles.excepciones.GestionHotelesException;

import java.time.LocalDate;

/**
 * Vista encargada de mostrar el menú y las operaciones de habitaciones.
 *
 * Submenú procedente de VistaConsola del Producto 2, añadido con ayuda de
 * IA (Claude).
 */
public class HabitacionView {

    private final HabitacionController controlador;
    private final Consola consola;

    public HabitacionView(HabitacionController controlador, Consola consola) {
        this.controlador = controlador;
        this.consola = consola;
    }

    public void mostrarMenu() {
        int opcion;

        do {
            System.out.println("\n----- HABITACIONES -----");
            System.out.println("1. Añadir habitación a un hotel");
            System.out.println("2. Listar habitaciones de un hotel");
            System.out.println("3. Buscar habitaciones disponibles por fechas");
            System.out.println("0. Volver");

            opcion = consola.leerEntero("Selecciona una opción: ");

            try {
                switch (opcion) {
                    case 1 -> altaHabitacion();

                    case 2 -> {
                        int idHotel = consola.leerEntero("ID del hotel: ");
                        consola.mostrarLista("Habitaciones del hotel",
                                controlador.listarHabitacionesHotel(idHotel));
                    }

                    case 3 -> buscarDisponibles();

                    case 0 -> { }

                    default -> System.out.println("Opción no válida.");
                }

            } catch (GestionHotelesException e) {
                consola.mostrarError(e);
            }

        } while (opcion != 0);
    }

    private void altaHabitacion() throws GestionHotelesException {
        int idHotel = consola.leerEntero("ID del hotel: ");

        consola.mostrarLista("Habitaciones actuales del hotel",
                controlador.listarHabitacionesHotel(idHotel));

        String categoria = consola.leerCategoria();

        // El id ya no se pide: lo genera la base de datos y se muestra al final
        int numero = consola.leerEntero("Número de habitación: ");
        int capacidad = consola.leerEntero("Capacidad (personas): ");
        double precio = consola.leerDecimal("Precio por noche (EUR): ");

        int id = switch (categoria) {
            case "estandar" -> controlador.altaHabitacionEstandar(
                    idHotel, numero, capacidad, precio,
                    consola.leerSiNo("¿Tiene escritorio? (s/n): "),
                    consola.leerSiNo("¿Tiene minibar? (s/n): "));

            case "superior" -> controlador.altaHabitacionSuperior(
                    idHotel, numero, capacidad, precio,
                    consola.leerSiNo("¿Tiene zona de estar? (s/n): "),
                    consola.leerSiNo("¿Tiene vistas? (s/n): "));

            case "suite" -> controlador.altaHabitacionSuite(
                    idHotel, numero, capacidad, precio,
                    consola.leerSiNo("¿Tiene salón independiente? (s/n): "),
                    consola.leerEntero("Número de baños: "));

            // No puede pasar: leerCategoria() solo devuelve esos tres valores
            default -> throw new IllegalStateException("Categoría desconocida: " + categoria);
        };

        System.out.println("Habitación añadida correctamente con ID " + id + ".");
    }

    private void buscarDisponibles() throws GestionHotelesException {
        int idHotel = consola.leerEntero("ID del hotel: ");

        LocalDate entrada = consola.leerFecha("Fecha de entrada (dd/mm/aaaa): ");
        LocalDate salida = consola.leerFecha("Fecha de salida (dd/mm/aaaa): ");

        if (consola.leerSiNo("¿Filtrar por número de personas? (s/n): ")) {
            int personas = consola.leerEntero("Número de personas: ");

            consola.mostrarLista("Habitaciones libres para " + personas + " persona(s)",
                    controlador.buscarHabitacionesDisponibles(
                            idHotel, entrada, salida, personas));

        } else {
            consola.mostrarLista("Habitaciones libres",
                    controlador.buscarHabitacionesDisponibles(
                            idHotel, entrada, salida));
        }
    }
}
