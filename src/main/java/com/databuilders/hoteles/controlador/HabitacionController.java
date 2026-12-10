
package com.databuilders.hoteles.controlador;

import com.databuilders.hoteles.excepciones.GestionHotelesException;
import com.databuilders.hoteles.modelo.Datos;
import com.databuilders.hoteles.modelo.Estandar;
import com.databuilders.hoteles.modelo.Habitacion;
import com.databuilders.hoteles.modelo.Suite;
import com.databuilders.hoteles.modelo.Superior;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

/**
 * Controlador encargado de gestionar las operaciones de habitaciones.
 * Actúa como puente entre HabitacionView y el modelo.
 *
 * Operaciones procedentes del Controlador del Producto 2, añadidas con
 * ayuda de IA (Claude).
 *
 * Producto 5: se añaden métodos de solo lectura que devuelven filas
 * (FilaHabitacion) para la tabla de la interfaz gráfica. Los métodos
 * anteriores no cambian.
 */
public class HabitacionController extends ControladorBase {

    public HabitacionController(Datos datos) {
        super(datos);
    }

    /** @return el id generado por la base de datos */
    public int altaHabitacionEstandar(int idHotel, int numero,
                                       int capacidad, double precioNoche,
                                       boolean tieneEscritorio, boolean tieneMinibar)
            throws GestionHotelesException {

        return datos.agregarHabitacion(idHotel,
                new Estandar(numero, capacidad, precioNoche,
                        tieneEscritorio, tieneMinibar));
    }

    /** @return el id generado por la base de datos */
    public int altaHabitacionSuperior(int idHotel, int numero,
                                       int capacidad, double precioNoche,
                                       boolean tieneZonaEstar, boolean tieneVistas)
            throws GestionHotelesException {

        return datos.agregarHabitacion(idHotel,
                new Superior(numero, capacidad, precioNoche,
                        tieneZonaEstar, tieneVistas));
    }

    /** @return el id generado por la base de datos */
    public int altaHabitacionSuite(int idHotel, int numero,
                                    int capacidad, double precioNoche,
                                    boolean tieneSalonIndependiente, int numeroBanos)
            throws GestionHotelesException {

        return datos.agregarHabitacion(idHotel,
                new Suite(numero, capacidad, precioNoche,
                        tieneSalonIndependiente, numeroBanos));
    }

    public List<String> listarHabitacionesHotel(int idHotel)
            throws GestionHotelesException {
        return aTexto(datos.listarHabitacionesHotel(idHotel));
    }

    public List<String> buscarHabitacionesDisponibles(
            int idHotel, LocalDate entrada, LocalDate salida)
            throws GestionHotelesException {

        return aTexto(datos.buscarHabitacionesDisponibles(
                idHotel, entrada, salida));
    }

    public List<String> buscarHabitacionesDisponibles(
            int idHotel, LocalDate entrada, LocalDate salida, int personas)
            throws GestionHotelesException {

        return aTexto(datos.buscarHabitacionesDisponibles(
                idHotel, entrada, salida, personas));
    }

    // ---------- Consultas para la interfaz gráfica (Producto 5) ----------

    /** Habitaciones de un hotel, como filas de tabla. */
    public List<FilaHabitacion> filasHabitacionesHotel(int idHotel)
            throws GestionHotelesException {
        return aFilas(datos.listarHabitacionesHotel(idHotel));
    }

    /** Habitaciones de un hotel libres entre dos fechas, como filas de tabla. */
    public List<FilaHabitacion> filasHabitacionesDisponibles(int idHotel,
            LocalDate entrada, LocalDate salida) throws GestionHotelesException {
        return aFilas(datos.buscarHabitacionesDisponibles(idHotel, entrada, salida));
    }

    /** Igual, pero solo las que admiten ese número de personas. */
    public List<FilaHabitacion> filasHabitacionesDisponibles(int idHotel,
            LocalDate entrada, LocalDate salida, int personas) throws GestionHotelesException {
        return aFilas(datos.buscarHabitacionesDisponibles(idHotel, entrada, salida, personas));
    }

    /**
     * Convierte las habitaciones del modelo en filas. Aquí, y no en la vista,
     * se mira la subclase de cada habitación para sacar su tipo y sus
     * características (añadido con ayuda de IA en el P5).
     */
    private static List<FilaHabitacion> aFilas(List<? extends Habitacion> habitaciones) {
        List<FilaHabitacion> filas = new ArrayList<>();
        for (Habitacion h : habitaciones) {
            String tipo;
            String caracteristicas;
            switch (h) {
                case Estandar e -> {
                    tipo = "Estándar";
                    caracteristicas = "Escritorio: " + siNo(e.isTieneEscritorio())
                            + " · minibar: " + siNo(e.isTieneMinibar());
                }
                case Superior s -> {
                    tipo = "Superior";
                    caracteristicas = "Zona de estar: " + siNo(s.isTieneZonaEstar())
                            + " · vistas: " + siNo(s.isTieneVistas());
                }
                case Suite s -> {
                    tipo = "Suite";
                    caracteristicas = "Salón independiente: " + siNo(s.isTieneSalonIndependiente())
                            + " · baños: " + s.getNumeroBanos();
                }
                default -> {
                    tipo = h.getClass().getSimpleName();
                    caracteristicas = "";
                }
            }
            filas.add(new FilaHabitacion(h.getId(), h.getNumero(), tipo, h.getCapacidad(),
                    h.getPrecioNoche(), caracteristicas));
        }
        return filas;
    }

    private static String siNo(boolean valor) {
        return valor ? "sí" : "no";
    }
}
