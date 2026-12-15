package com.databuilders.hoteles.controlador;

/**
 * Datos de una habitación para una fila de tabla de la interfaz gráfica
 * (Producto 5). El tipo y las características propias de cada subclase
 * (escritorio, vistas, baños...) llegan ya como texto, para que la vista no
 * tenga que distinguir entre Estandar, Superior y Suite.
 *
 * Creado con ayuda de IA (Claude) en el Producto 5.
 *
 * @param tipo            "Estándar", "Superior" o "Suite"
 * @param caracteristicas atributos propios del tipo, en texto
 */
public record FilaHabitacion(int id, int numero, String tipo, int capacidad,
                             double precioNoche, String caracteristicas) {

    /** Texto con el que se muestra en las listas de selección (pantalla de reservas). */
    @Override
    public String toString() {
        return String.format("[%d] Hab. %d · %s · %d pers. · %.2f €/noche",
                id, numero, tipo, capacidad, precioNoche);
    }
}
