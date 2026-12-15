package com.databuilders.hoteles.controlador;

/**
 * Datos de un hotel para una fila de tabla de la interfaz gráfica
 * (Producto 5), como FilaCliente: por columnas y sin exponer el objeto Hotel.
 *
 * Creado con ayuda de IA (Claude) en el Producto 5.
 *
 * @param habitaciones número de habitaciones del hotel
 */
public record FilaHotel(int id, String nombre, String ciudad, int habitaciones) {

    /** Texto con el que se muestra en las listas desplegables de la interfaz. */
    @Override
    public String toString() {
        return "[" + id + "] " + nombre + " (" + ciudad + ")";
    }
}
