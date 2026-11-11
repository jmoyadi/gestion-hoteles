
package com.databuilders.hoteles.controlador;

import com.databuilders.hoteles.excepciones.DatosInvalidosException;
import com.databuilders.hoteles.excepciones.GestionHotelesException;
import com.databuilders.hoteles.modelo.Datos;
import com.databuilders.hoteles.modelo.EstadoReserva;
import com.databuilders.hoteles.modelo.Reserva;
import com.databuilders.hoteles.modelo.Cliente;
import com.databuilders.hoteles.modelo.Hotel;
import com.databuilders.hoteles.modelo.Habitacion;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

/**
 * Controlador encargado de gestionar las operaciones de reservas.
 * Actúa como puente entre ReservaView y el modelo.
 *
 * Operaciones procedentes del Controlador del Producto 2, añadidas con
 * ayuda de IA (Claude).
 */
public class ReservaController extends ControladorBase {

    public ReservaController(Datos datos) {
        super(datos);
    }

    public List<String> listarReservas()
            throws GestionHotelesException {
        return aTexto(datos.listarReservas());
    }

    public List<String> buscarReservaPorId(int idReserva)
            throws GestionHotelesException {
        return aTexto(List.of(datos.buscarReservaPorId(idReserva)));
    }


    /** Crea una reserva. El id lo genera la base de datos. @return el id generado */
    public int altaReserva(int idCliente, int idHotel,
                            LocalDate fechaEntrada, LocalDate fechaSalida,
                            int numPersonas, List<Integer> idsHabitaciones)
            throws GestionHotelesException {

        Cliente cliente = datos.buscarClientePorId(idCliente);
        Hotel hotel = datos.buscarHotelPorId(idHotel);

        List<Habitacion> habitacionesHotel = hotel.getHabitaciones();
        List<Habitacion> habitacionesReserva = new ArrayList<>();

        for (int idHabitacion : idsHabitaciones) {
            Habitacion encontrada = null;

            for (Habitacion habitacion : habitacionesHotel) {
                if (habitacion.getId() == idHabitacion) {
                    encontrada = habitacion;
                    break;
                }
            }

            // DatosInvalidosException (no IllegalArgumentException): es un error
            // del usuario y la vista solo captura GestionHotelesException; con
            // IllegalArgumentException el programa se cerraba.
            if (encontrada == null) {
                throw new DatosInvalidosException(
                        "La habitación con ID " + idHabitacion
                                + " no pertenece al hotel seleccionado."
                );
            }

            habitacionesReserva.add(encontrada);
        }

        Reserva reserva = new Reserva(
                fechaEntrada,
                fechaSalida,
                numPersonas,
                cliente,
                hotel,
                habitacionesReserva
        );

        return datos.agregarReserva(reserva);
    }


    public void cancelarReserva(int idReserva)
            throws GestionHotelesException {
        datos.cancelarReserva(idReserva);
    }

    public void modificarReserva(int idReserva, LocalDate entrada,
                                 LocalDate salida, int personas, List<Integer> idsHabitaciones)
            throws GestionHotelesException {

        datos.modificarReserva(idReserva, entrada, salida,
                personas, idsHabitaciones);
    }

    public List<String> buscarReservasPorHotel(int idHotel)
            throws GestionHotelesException {
        return aTexto(datos.buscarReservasPorHotel(idHotel));
    }

    public List<String> buscarReservasPorFechaEntrada(LocalDate fecha)
            throws GestionHotelesException {
        return aTexto(datos.buscarReservasPorFechaEntrada(fecha));
    }

    public List<String> buscarReservasPorFechaSalida(LocalDate fecha)
            throws GestionHotelesException {
        return aTexto(datos.buscarReservasPorFechaSalida(fecha));
    }

    public List<String> buscarReservasPorEstado(String estado)
            throws GestionHotelesException {

        EstadoReserva estadoReserva = estadoDeTexto(estado);
        return aTexto(datos.buscarReservasPorEstado(estadoReserva));
    }

    private EstadoReserva estadoDeTexto(String estado) {

        if (estado == null) {
            throw new IllegalArgumentException("El estado no puede ser nulo.");
        }

        return switch (estado.trim().toLowerCase()) {
            case "confirmada" -> EstadoReserva.CONFIRMADA;
            case "cancelada" -> EstadoReserva.CANCELADA;
            case "finalizada" -> EstadoReserva.FINALIZADA;
            default -> throw new IllegalArgumentException("Estado no válido.");
        };
    }
}
