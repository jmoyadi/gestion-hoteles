package com.databuilders.hoteles.controlador;

/**
 * Datos de un cliente para mostrarlo en una fila de una tabla de la interfaz
 * gráfica (Producto 5).
 *
 * Los controladores devuelven a la vista textos (List<String>) para que la
 * vista no conozca las clases del modelo. Una tabla necesita los datos por
 * columnas y el id del cliente seleccionado, así que este record los da por
 * separado, sin exponer el objeto Cliente (ni nada de JPA) a la vista.
 *
 * Creado con ayuda de IA (Claude) en el Producto 5.
 *
 * @param reservas número de reservas del cliente (incluidas las canceladas)
 */
public record FilaCliente(int id, String nombre, String apellidos, String email, int reservas) {

    /** Texto con el que se muestra en las listas desplegables de la interfaz. */
    @Override
    public String toString() {
        return "[" + id + "] " + nombre + " " + apellidos;
    }
}
