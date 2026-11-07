
package com.databuilders.hoteles.controlador;

import com.databuilders.hoteles.excepciones.GestionHotelesException;
import com.databuilders.hoteles.modelo.Datos;
import com.databuilders.hoteles.modelo.Estandar;
import com.databuilders.hoteles.modelo.Suite;
import com.databuilders.hoteles.modelo.Superior;

import java.time.LocalDate;
import java.util.List;

/**
 * Controlador encargado de gestionar las operaciones de habitaciones.
 * Actúa como puente entre HabitacionView y el modelo.
 *
 * Operaciones procedentes del Controlador del Producto 2, añadidas con
 * ayuda de IA (Claude).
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
}
