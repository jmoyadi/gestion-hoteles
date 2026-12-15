package com.databuilders.hoteles.controlador;

import java.time.LocalDate;
import java.util.List;

/**
 * Datos de una reserva para una fila de tabla de la interfaz gráfica
 * (Producto 5). Lleva los ids del cliente, del hotel y de las habitaciones
 * para que la pantalla pueda modificar la reserva sin conocer las clases del
 * modelo.
 *
 * Creado con ayuda de IA (Claude) en el Producto 5.
 *
 * @param habitaciones    números de puerta de las habitaciones, en texto
 * @param idsHabitaciones ids de las habitaciones (los que pide modificarReserva)
 * @param estado          "Confirmada", "Cancelada" o "Finalizada"
 */
public record FilaReserva(int id, int idCliente, String cliente, int idHotel, String hotel,
                          LocalDate entrada, LocalDate salida, long noches, int personas,
                          String habitaciones, List<Integer> idsHabitaciones,
                          double importe, String estado) {
}
