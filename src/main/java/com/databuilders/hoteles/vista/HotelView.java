
package com.databuilders.hoteles.vista;

import com.databuilders.hoteles.controlador.HotelController;
import com.databuilders.hoteles.excepciones.GestionHotelesException;

import java.time.LocalDate;

/**
 * Vista encargada de mostrar el menú y las operaciones de hoteles.
 *
 * Submenú procedente de VistaConsola del Producto 2, añadido con ayuda de
 * IA (Claude).
 */
public class HotelView {

    private final HotelController controlador;
    private final Consola consola;

    public HotelView(HotelController controlador, Consola consola) {
        this.controlador = controlador;
        this.consola = consola;
    }

    public void mostrarMenu() {
        int opcion;

        do {
            System.out.println("\n----- HOTELES -----");
            System.out.println("1. Mostrar hoteles");
            System.out.println("2. Añadir hotel");
            System.out.println("3. Buscar hoteles por ciudad");
            System.out.println("4. Habitaciones disponibles hoy en un hotel");
            System.out.println("5. Habitaciones de una categoría");
            System.out.println("6. Número de habitaciones disponibles");
            System.out.println("0. Volver");

            opcion = consola.leerEntero("Selecciona una opción: ");

            try {
                switch (opcion) {
                    case 1 -> consola.mostrarLista(
                            "Hoteles de la cadena",
                            controlador.listarHoteles());

                    case 2 -> altaHotel();

                    case 3 -> {
                        String ciudad = consola.leerTexto("Ciudad: ");
                        consola.mostrarLista("Hoteles en " + ciudad,
                                controlador.buscarHotelesPorCiudad(ciudad));
                    }

                    case 4 -> {
                        int idHotel = consola.leerEntero("ID del hotel: ");
                        consola.mostrarLista("Habitaciones libres hoy",
                                controlador.habitacionesDisponiblesHoy(idHotel));
                    }

                    case 5 -> {
                        int idHotel = consola.leerEntero("ID del hotel: ");
                        String categoria = consola.leerCategoria();

                        consola.mostrarLista("Habitaciones de categoría " + categoria,
                                controlador.habitacionesPorCategoria(idHotel, categoria));
                    }

                    case 6 -> {
                        int idHotel = consola.leerEntero("ID del hotel: ");
                        LocalDate entrada = consola.leerFecha(
                                "Fecha de entrada (dd/mm/aaaa): ");
                        LocalDate salida = consola.leerFecha(
                                "Fecha de salida (dd/mm/aaaa): ");

                        int libres = controlador.contarHabitacionesDisponibles(
                                idHotel, entrada, salida);

                        System.out.println("Habitaciones disponibles: " + libres);
                    }

                    case 0 -> { }

                    default -> System.out.println("Opción no válida.");
                }

            } catch (GestionHotelesException e) {
                consola.mostrarError(e);
            }

        } while (opcion != 0);
    }

    private void altaHotel() throws GestionHotelesException {
        // El id ya no se pide: lo genera la base de datos y se muestra al final
        String nombre = consola.leerTexto("Nombre: ");
        String ciudad = consola.leerTexto("Ciudad: ");

        int id = controlador.altaHotel(nombre, ciudad);

        System.out.println("Hotel añadido correctamente con ID " + id + ".");
    }
}
