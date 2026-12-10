
package com.databuilders.hoteles.controlador;

import com.databuilders.hoteles.modelo.Datos;
import com.databuilders.hoteles.modelo.Hotel;
import com.databuilders.hoteles.modelo.Habitacion;
import com.databuilders.hoteles.modelo.Estandar;
import com.databuilders.hoteles.modelo.Superior;
import com.databuilders.hoteles.modelo.Suite;
import com.databuilders.hoteles.excepciones.GestionHotelesException;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

/**
 * Controlador encargado de gestionar las operaciones de hoteles.
 * Actúa como puente entre HotelView y el modelo.
 *
 * Operaciones procedentes del Controlador del Producto 2, añadidas con
 * ayuda de IA (Claude).
 * Consultas de habitaciones a través de Datos corregidas con ayuda de IA
 * (Claude) en el Producto 3.
 *
 * Producto 5: se añaden métodos de solo lectura que devuelven filas
 * (FilaHotel) para la tabla de la interfaz gráfica. Los métodos anteriores no
 * cambian.
 */
public class HotelController extends ControladorBase {

    public HotelController(Datos datos) {
        super(datos);
    }

    /** Da de alta un hotel. El id lo genera la base de datos. @return el id generado */
    public int altaHotel(String nombre, String ciudad)
            throws GestionHotelesException {
        return datos.agregarHotel(new Hotel(nombre, ciudad));
    }

    public List<String> listarHoteles()
            throws GestionHotelesException {
        return aTexto(datos.listarHoteles());
    }

    public List<String> buscarHotelesPorCiudad(String ciudad)
            throws GestionHotelesException {
        return aTexto(datos.buscarHotelesPorCiudad(ciudad));
    }

    /**
     * Habitaciones de un hotel libres hoy (de hoy a mañana).
     * Se piden a Datos, que es el único que accede a los datos: en el P3
     * Datos usará los DAO y este método seguirá funcionando sin cambios.
     */
    public List<String> habitacionesDisponiblesHoy(int idHotel)
            throws GestionHotelesException {
        LocalDate hoy = LocalDate.now();
        return aTexto(datos.buscarHabitacionesDisponibles(idHotel, hoy, hoy.plusDays(1)));
    }

    /**
     * Habitaciones de un hotel de una categoría. El controlador solo traduce
     * la opción de la vista a la clase del modelo; el filtro lo hace
     * Datos.listarHabitacionesPorCategoria.
     */
    public List<String> habitacionesPorCategoria(int idHotel, String categoria)
            throws GestionHotelesException {
        return aTexto(datos.listarHabitacionesPorCategoria(idHotel, claseDeCategoria(categoria)));
    }

    /** Número de habitaciones de un hotel libres entre dos fechas. */
    public int contarHabitacionesDisponibles(
            int idHotel, LocalDate entrada, LocalDate salida)
            throws GestionHotelesException {
        return datos.contarHabitacionesDisponibles(idHotel, entrada, salida);
    }

    // ---------- Consultas para la interfaz gráfica (Producto 5) ----------

    /** Todos los hoteles, como filas de tabla. */
    public List<FilaHotel> filasHoteles() throws GestionHotelesException {
        return aFilas(datos.listarHoteles());
    }

    /** Hoteles de una ciudad, como filas de tabla. */
    public List<FilaHotel> filasHotelesPorCiudad(String ciudad)
            throws GestionHotelesException {
        return aFilas(datos.buscarHotelesPorCiudad(ciudad));
    }

    /** Convierte los hoteles del modelo en filas (añadido con ayuda de IA en el P5). */
    private static List<FilaHotel> aFilas(List<Hotel> hoteles) {
        List<FilaHotel> filas = new ArrayList<>();
        for (Hotel hotel : hoteles) {
            filas.add(new FilaHotel(hotel.getId(), hotel.getNombre(), hotel.getCiudad(),
                    hotel.getHabitaciones().size()));
        }
        return filas;
    }

    /**
     * Traduce la categoría que elige el usuario en la vista a la clase hija
     * de Habitacion. Así la vista no necesita importar clases del modelo.
     */
    private Class<? extends Habitacion> claseDeCategoria(String categoria) {
        return switch (categoria.toUpperCase()) {
            case "ESTANDAR" -> Estandar.class;
            case "SUPERIOR" -> Superior.class;
            case "SUITE" -> Suite.class;
            default -> throw new IllegalArgumentException("Categoría no válida.");
        };
    }
}
