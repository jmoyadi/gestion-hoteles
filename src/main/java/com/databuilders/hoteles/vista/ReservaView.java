
package com.databuilders.hoteles.vista;

import com.databuilders.hoteles.controlador.ClienteController;
import com.databuilders.hoteles.controlador.HabitacionController;
import com.databuilders.hoteles.controlador.ReservaController;
import com.databuilders.hoteles.excepciones.GestionHotelesException;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

/**
 * Vista encargada de mostrar el menú y las operaciones de reservas.
 */
public class ReservaView {

    private final ReservaController controlador;
    private final ClienteController clienteController;
    private final HabitacionController habitacionController;
    private final Consola consola;

    public ReservaView(
            ReservaController controlador,
            ClienteController clienteController,
            HabitacionController habitacionController,
            Consola consola) {

        this.controlador = controlador;
        this.clienteController = clienteController;
        this.habitacionController = habitacionController;
        this.consola = consola;
    }

    public void mostrarMenu() {
        int opcion;

        do {
            System.out.println("\n----- RESERVAS -----");
            System.out.println("1. Listar reservas");
            System.out.println("2. Consultar reserva por ID");
            System.out.println("3. Crear reserva");
            System.out.println("4. Cancelar reserva");
            System.out.println("5. Buscar reservas");
            System.out.println("6. Modificar reserva");
            System.out.println("0. Volver");

            opcion = consola.leerEntero("Selecciona una opción: ");

            try {
                switch (opcion) {
                    case 1 -> consola.mostrarLista(
                            "Reservas registradas",
                            controlador.listarReservas());

                    case 2 -> {
                        int id = consola.leerEntero("ID de la reserva: ");
                        consola.mostrarLista(
                                "Reserva consultada",
                                controlador.buscarReservaPorId(id));
                    }

                    case 3 -> altaReserva();

                    case 4 -> cancelarReserva();

                    case 5 -> buscarReservas();

                    case 6 -> modificarReserva();

                    case 0 -> { }

                    default -> System.out.println("Opción no válida.");
                }

            } catch (GestionHotelesException e) {
                consola.mostrarError(e);
            }

        } while (opcion != 0);
    }

    private void altaReserva() throws GestionHotelesException {
        // El id de la reserva ya no se pide: lo genera la base de datos
        int idCliente = consola.leerEntero("ID del cliente: ");
        int idHotel = consola.leerEntero("ID del hotel: ");

        LocalDate entrada = consola.leerFecha(
                "Fecha de entrada (dd/mm/aaaa): ");
        LocalDate salida = consola.leerFecha(
                "Fecha de salida (dd/mm/aaaa): ");

        List<String> disponibles =
                habitacionController.buscarHabitacionesDisponibles(
                        idHotel, entrada, salida);

        if (disponibles.isEmpty()) {
            System.out.println(
                    "No hay habitaciones disponibles en esas fechas.");
            return;
        }

        consola.mostrarLista("Habitaciones disponibles en esas fechas", disponibles);

        int personas = consola.leerEntero("Número de personas: ");

        List<Integer> idsHabitaciones = leerIdsHabitaciones();

        if (idsHabitaciones.isEmpty()) {
            System.out.println(
                    "Debes seleccionar al menos una habitación.");
            return;
        }

        int idReserva = controlador.altaReserva(
                idCliente,
                idHotel,
                entrada,
                salida,
                personas,
                idsHabitaciones
        );

        System.out.println("Reserva creada correctamente con ID " + idReserva + ".");
    }


    private void cancelarReserva() throws GestionHotelesException {
        int id = consola.leerEntero(
                "ID de la reserva que quieres cancelar: ");

        consola.mostrarLista(
                "Reserva a cancelar",
                controlador.buscarReservaPorId(id));

        if (consola.leerSiNo("¿Seguro que quieres cancelar esta reserva? (s/n): ")) {
            controlador.cancelarReserva(id);
            System.out.println("Reserva cancelada correctamente.");
        } else {
            System.out.println("Operación cancelada.");
        }
    }


    private void buscarReservas() throws GestionHotelesException {
        System.out.println(
                "Buscar por: 1. Cliente  2. Hotel  3. Fecha de entrada"
                        + "  4. Fecha de salida  5. Estado");

        switch (consola.leerEntero("Elige el criterio: ")) {

            case 1 -> {
                int idCliente = consola.leerEntero("ID del cliente: ");

                consola.mostrarLista(
                        "Reservas del cliente",
                        clienteController.consultarReservasCliente(idCliente));
            }

            case 2 -> {
                int idHotel = consola.leerEntero("ID del hotel: ");

                consola.mostrarLista(
                        "Reservas del hotel",
                        controlador.buscarReservasPorHotel(idHotel));
            }

            case 3 -> {
                LocalDate fecha = consola.leerFecha(
                        "Fecha de entrada (dd/mm/aaaa): ");

                consola.mostrarLista(
                        "Reservas con entrada el "
                                + consola.formatearFecha(fecha),
                        controlador.buscarReservasPorFechaEntrada(fecha));
            }

            case 4 -> {
                LocalDate fecha = consola.leerFecha(
                        "Fecha de salida (dd/mm/aaaa): ");

                consola.mostrarLista(
                        "Reservas con salida el "
                                + consola.formatearFecha(fecha),
                        controlador.buscarReservasPorFechaSalida(fecha));
            }

            case 5 -> {
                String estado = leerEstado();

                consola.mostrarLista(
                        "Reservas en estado " + estado,
                        controlador.buscarReservasPorEstado(estado));
            }

            default -> System.out.println("Criterio no válido.");
        }
    }

    private void modificarReserva() throws GestionHotelesException {
        int idReserva = consola.leerEntero(
                "ID de la reserva que quieres modificar: ");

        consola.mostrarLista(
                "Reserva actual",
                controlador.buscarReservaPorId(idReserva));

        System.out.println(
                "Introduce los datos nuevos "
                        + "(el cliente y el hotel no se pueden cambiar).");

        LocalDate entrada = consola.leerFecha(
                "Nueva fecha de entrada (dd/mm/aaaa): ");

        LocalDate salida = consola.leerFecha(
                "Nueva fecha de salida (dd/mm/aaaa): ");

        int personas = consola.leerEntero("Número de personas: ");

        List<Integer> idsHabitaciones = leerIdsHabitaciones();

        if (idsHabitaciones.isEmpty()) {
            System.out.println(
                    "Debes seleccionar al menos una habitación.");
            return;
        }

        controlador.modificarReserva(
                idReserva,
                entrada,
                salida,
                personas,
                idsHabitaciones);

        System.out.println("Reserva modificada correctamente.");
    }

    private List<Integer> leerIdsHabitaciones() {
        List<Integer> idsHabitaciones = new ArrayList<>();

        System.out.println(
                "Introduce los ID de las habitaciones que quieres reservar.");
        System.out.println("Escribe 0 cuando hayas terminado.");

        while (true) {
            int idHabitacion = consola.leerEntero("ID de habitación: ");

            if (idHabitacion == 0) {
                break;
            }

            idsHabitaciones.add(idHabitacion);
        }

        return idsHabitaciones;
    }

    /**
     * Pide el estado con un menú numerado, como la categoría en HotelView:
     * así no hay errores de escritura. Devuelve el estado como texto porque
     * la vista no conoce el enumerado EstadoReserva del modelo; la traducción
     * la hace ReservaController.
     */
    private String leerEstado() {
        while (true) {
            System.out.println(
                    "Estado: 1. Confirmada  2. Cancelada  3. Finalizada");

            switch (consola.leerEntero("Elige el estado: ")) {
                case 1 -> {
                    return "confirmada";
                }
                case 2 -> {
                    return "cancelada";
                }
                case 3 -> {
                    return "finalizada";
                }
                default -> System.out.println("Estado no válido.");
            }
        }
    }
}
