package com.databuilders.hoteles.modelo;

import com.databuilders.hoteles.excepciones.DatosInvalidosException;
import com.databuilders.hoteles.excepciones.ElementoDuplicadoException;
import com.databuilders.hoteles.excepciones.ElementoNoEncontradoException;
import com.databuilders.hoteles.excepciones.HabitacionNoDisponibleException;
import com.databuilders.hoteles.excepciones.OperacionNoPermitidaException;
import com.databuilders.hoteles.excepciones.PersistenciaException;
import com.databuilders.hoteles.modelo.dao.ClienteDAO;
import com.databuilders.hoteles.modelo.dao.DAOFactory;
import com.databuilders.hoteles.modelo.dao.HabitacionDAO;
import com.databuilders.hoteles.modelo.dao.HotelDAO;
import com.databuilders.hoteles.modelo.dao.ReservaDAO;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * Operaciones del modelo de la aplicación (MVC) y sus reglas de negocio.
 *
 * Desde el Producto 3 los datos no se guardan en colecciones, sino en la
 * base de datos MySQL. Datos no sabe cómo: usa las interfaces DAO
 * (ClienteDAO, HotelDAO, HabitacionDAO y ReservaDAO), que le da una
 * DAOFactory. Así los controladores y las vistas no han cambiado: siguen
 * llamando a los mismos métodos de Datos.
 *
 * Reparto del trabajo:
 * - Los DAO guardan y leen, cada uno su tabla.
 * - Datos comprueba las reglas antes de guardar (el número de habitación no
 *   se repite en el hotel, las habitaciones están libres, el cliente no
 *   tiene reservas antes de borrarlo...) y monta las relaciones entre los
 *   objetos que devuelven los DAO (las habitaciones de un hotel, las
 *   reservas de un cliente).
 * - La base de datos vuelve a comprobar las reglas importantes (claves
 *   foráneas, claves únicas y procedimientos): es la segunda barrera.
 *
 * En las altas, el objeto se crea sin id; Datos lo guarda, recibe el id que
 * ha generado MySQL y se lo asigna con asignarId().
 *
 * Gestión de excepciones propias y paso de las colecciones a los DAO con
 * ayuda de IA (Claude).
 */
public class Datos {

    private final ClienteDAO clienteDAO;
    private final HotelDAO hotelDAO;
    private final HabitacionDAO habitacionDAO;
    private final ReservaDAO reservaDAO;

    /**
     * @param fabrica fábrica de la tecnología de persistencia que se va a
     *                usar (en el Producto 3, DAOFactory.Tipo.JDBC)
     */
    public Datos(DAOFactory fabrica) {
        if (fabrica == null) {
            throw new IllegalArgumentException("La fábrica de DAO no puede ser nula.");
        }
        this.clienteDAO = fabrica.getClienteDAO();
        this.hotelDAO = fabrica.getHotelDAO();
        this.habitacionDAO = fabrica.getHabitacionDAO();
        this.reservaDAO = fabrica.getReservaDAO();
    }

    // ---------- Altas ----------

    /**
     * Guarda un cliente nuevo y le asigna el id generado.
     *
     * @return el id del cliente
     * @throws ElementoDuplicadoException si ya hay un cliente con ese email
     */
    public int agregarCliente(Cliente cliente)
            throws ElementoDuplicadoException, PersistenciaException {
        if (cliente == null) {
            throw new IllegalArgumentException("El cliente no puede ser nulo.");
        }
        cliente.asignarId(clienteDAO.insertar(cliente));
        return cliente.getId();
    }

    /** Guarda un hotel nuevo y le asigna el id generado. @return el id del hotel */
    public int agregarHotel(Hotel hotel) throws PersistenciaException {
        if (hotel == null) {
            throw new IllegalArgumentException("El hotel no puede ser nulo.");
        }
        hotel.asignarId(hotelDAO.insertar(hotel));
        return hotel.getId();
    }

    /**
     * Añade una habitación nueva a un hotel. El número de puerta solo tiene
     * que ser único dentro del hotel: se comprueba aquí, con un mensaje que
     * incluye el nombre del hotel, y lo vuelve a comprobar la base de datos.
     * El id ya no hay que comprobarlo: lo genera MySQL.
     *
     * @return el id de la habitación
     */
    public int agregarHabitacion(int idHotel, Habitacion habitacion)
            throws ElementoNoEncontradoException, ElementoDuplicadoException,
            PersistenciaException {
        if (habitacion == null) {
            throw new IllegalArgumentException("La habitación no puede ser nula.");
        }

        Hotel hotel = buscarHotelPorId(idHotel);
        for (Habitacion existente : hotel.getHabitaciones()) {
            if (existente.getNumero() == habitacion.getNumero()) {
                throw new ElementoDuplicadoException("Ya existe la habitación número "
                        + habitacion.getNumero() + " en el hotel " + hotel.getNombre() + ".");
            }
        }

        // JPA necesita el hotel de la habitación para la columna hotel_id
        // (Producto 4); con JDBC no se usa, porque el DAO recibe idHotel.
        habitacion.asignarHotel(hotel);
        habitacion.asignarId(habitacionDAO.insertar(idHotel, habitacion));
        return habitacion.getId();
    }

    /**
     * Registra una reserva nueva. Las reglas de la propia reserva (fechas,
     * personas, habitaciones del hotel, capacidad) ya las ha comprobado su
     * constructor. Aquí se comprueba lo que depende de las demás reservas:
     * que las habitaciones estén libres. Todo se comprueba ANTES de guardar.
     *
     * El procedimiento crear_reserva lo vuelve a comprobar dentro de una
     * transacción, por si otro usuario reserva la misma habitación a la vez.
     *
     * @return el id de la reserva
     */
    public int agregarReserva(Reserva reserva) throws DatosInvalidosException,
            ElementoNoEncontradoException, HabitacionNoDisponibleException,
            PersistenciaException {
        if (reserva == null) {
            throw new IllegalArgumentException("La reserva no puede ser nula.");
        }

        Set<Integer> libres = idsDe(habitacionDAO.buscarDisponibles(reserva.getHotel().getId(),
                reserva.getFechaEntrada(), reserva.getFechaSalida()));
        for (Habitacion habitacion : reserva.getHabitaciones()) {
            if (!libres.contains(habitacion.getId())) {
                throw new HabitacionNoDisponibleException("La habitación "
                        + habitacion.getNumero() + " ya está reservada en esas fechas.");
            }
        }

        reserva.asignarId(reservaDAO.insertar(reserva));
        return reserva.getId();
    }

    // ---------- Operaciones sobre reservas ----------

    /**
     * Cancela una reserva. Primero se aplica la regla del modelo
     * (Reserva.cancelar(): no se cancela una reserva ya cancelada o
     * finalizada) y después se guarda el cambio con el procedimiento
     * cancelar_reserva. Una reserva cancelada deja de ocupar sus habitaciones.
     */
    public void cancelarReserva(int idReserva) throws ElementoNoEncontradoException,
            OperacionNoPermitidaException, PersistenciaException {
        Reserva reserva = buscarReservaPorId(idReserva);
        reserva.cancelar();
        reservaDAO.cancelar(idReserva);
    }

    /**
     * Pasa a FINALIZADA las reservas confirmadas cuya fecha de salida ya ha
     * pasado (procedimiento finalizar_reservas). Se llama al arrancar la
     * aplicación. Una reserva finalizada ya no se puede cancelar ni
     * modificar (lo comprueban Reserva.cancelar() y Reserva.modificar()).
     *
     * Mejora añadida con ayuda de IA (Claude) en el Producto 3.
     *
     * @return cuántas reservas se han finalizado
     */
    public int finalizarReservasPasadas() throws PersistenciaException {
        return reservaDAO.finalizarPasadas();
    }

    /**
     * Modifica las fechas, el número de personas y las habitaciones de una
     * reserva confirmada, y recalcula su importe. El cliente y el hotel no cambian.
     *
     * 1. Se lee la reserva y las habitaciones de su hotel.
     * 2. Las nuevas habitaciones se buscan dentro de ese hotel.
     * 3. Reserva.modificar() comprueba las reglas (confirmada, fechas,
     *    personas, capacidad) y recalcula el importe; si algo falla no se
     *    guarda nada.
     * 4. ReservaDAO.modificar() guarda los cambios en una transacción y
     *    comprueba que las habitaciones estén libres sin contar la propia reserva.
     */
    public void modificarReserva(int idReserva, LocalDate nuevaEntrada, LocalDate nuevaSalida,
                                 int nuevasPersonas, List<Integer> idsHabitaciones)
            throws ElementoNoEncontradoException, OperacionNoPermitidaException,
            DatosInvalidosException, HabitacionNoDisponibleException, PersistenciaException {
        Reserva reserva = buscarReservaPorId(idReserva);
        Hotel hotel = reserva.getHotel();
        cargarHabitaciones(hotel);

        List<Habitacion> nuevas = new ArrayList<>();
        if (idsHabitaciones != null) {
            for (int idHabitacion : idsHabitaciones) {
                nuevas.add(hotel.buscarHabitacion(idHabitacion));
            }
        }

        reserva.modificar(nuevaEntrada, nuevaSalida, nuevasPersonas, nuevas);
        reservaDAO.modificar(reserva);
    }

    // ---------- Búsquedas por id ----------
    // Lanzan ElementoNoEncontradoException en lugar de devolver null
    // (evita NullPointerException en quien las llama).

    /** El cliente con sus reservas cargadas (para mostrarlas y contarlas). */
    public Cliente buscarClientePorId(int id)
            throws ElementoNoEncontradoException, PersistenciaException {
        Cliente cliente = clienteDAO.buscarPorId(id);
        cargarReservas(cliente);
        return cliente;
    }

    /** El hotel con sus habitaciones cargadas (las necesita Reserva para validarse). */
    public Hotel buscarHotelPorId(int id)
            throws ElementoNoEncontradoException, PersistenciaException {
        Hotel hotel = hotelDAO.buscarPorId(id);
        cargarHabitaciones(hotel);
        return hotel;
    }

    public Reserva buscarReservaPorId(int id)
            throws ElementoNoEncontradoException, PersistenciaException {
        return reservaDAO.buscarPorId(id);
    }

    // ---------- Listados ----------
    // Las listas de reservas ya vienen ordenadas por fecha de entrada y id
    // desde el DAO (ORDER BY), como pedía el caso práctico.

    public List<Cliente> listarClientes() throws PersistenciaException {
        return conReservas(clienteDAO.listar());
    }

    public List<Hotel> listarHoteles() throws PersistenciaException {
        return conHabitaciones(hotelDAO.listar());
    }

    public List<Reserva> listarReservas() throws PersistenciaException {
        return reservaDAO.listar();
    }

    // ---------- Búsquedas por criterio ----------

    public List<Cliente> buscarClientesPorNombre(String texto) throws PersistenciaException {
        if (texto == null || texto.isBlank()) {
            return new ArrayList<>();
        }
        return conReservas(clienteDAO.buscarPorNombre(texto));
    }

    public List<Hotel> buscarHotelesPorCiudad(String ciudad) throws PersistenciaException {
        if (ciudad == null || ciudad.isBlank()) {
            return new ArrayList<>();
        }
        return conHabitaciones(hotelDAO.buscarPorCiudad(ciudad));
    }

    /**
     * Reservas de un cliente. Lanza una excepción si el cliente no existe,
     * para distinguir "no tiene reservas" de "ese cliente no existe".
     */
    public List<Reserva> consultarReservasCliente(int idCliente)
            throws ElementoNoEncontradoException, PersistenciaException {
        clienteDAO.buscarPorId(idCliente);
        return reservaDAO.buscarPorCliente(idCliente);
    }

    /** Reservas de un hotel. Lanza una excepción si el hotel no existe. */
    public List<Reserva> buscarReservasPorHotel(int idHotel)
            throws ElementoNoEncontradoException, PersistenciaException {
        hotelDAO.buscarPorId(idHotel);
        return reservaDAO.buscarPorHotel(idHotel);
    }

    /** Reservas cuya fecha de entrada es exactamente la indicada. */
    public List<Reserva> buscarReservasPorFechaEntrada(LocalDate fecha)
            throws PersistenciaException {
        if (fecha == null) {
            throw new IllegalArgumentException("La fecha no puede ser nula.");
        }
        return reservaDAO.buscarPorFechaEntrada(fecha);
    }

    /** Reservas cuya fecha de salida es exactamente la indicada. */
    public List<Reserva> buscarReservasPorFechaSalida(LocalDate fecha)
            throws PersistenciaException {
        if (fecha == null) {
            throw new IllegalArgumentException("La fecha no puede ser nula.");
        }
        return reservaDAO.buscarPorFechaSalida(fecha);
    }

    /** Reservas en un estado (confirmada, cancelada o finalizada). */
    public List<Reserva> buscarReservasPorEstado(EstadoReserva estado)
            throws PersistenciaException {
        if (estado == null) {
            throw new IllegalArgumentException("El estado no puede ser nulo.");
        }
        return reservaDAO.buscarPorEstado(estado);
    }

    // ---------- Modificar y eliminar clientes ----------

    /**
     * Cambia los datos de un cliente. Se validan creando un Cliente con los
     * datos nuevos: si alguno es incorrecto se lanza la excepción y no se
     * guarda nada. El DAO avisa si el cliente no existe o si el nuevo email
     * ya es de otro cliente.
     */
    public void modificarCliente(int id, String nombre, String apellidos, String email)
            throws ElementoNoEncontradoException, ElementoDuplicadoException,
            DatosInvalidosException, PersistenciaException {
        clienteDAO.actualizar(new Cliente(id, nombre, apellidos, email));
    }

    /**
     * Elimina un cliente. Solo se permite si no tiene ninguna reserva, ni
     * siquiera cancelada: es la misma restricción que pone la base de datos
     * (una reserva no puede apuntar a un cliente que ya no existe).
     */
    public void eliminarCliente(int id) throws ElementoNoEncontradoException,
            OperacionNoPermitidaException, PersistenciaException {
        Cliente cliente = clienteDAO.buscarPorId(id);

        if (clienteDAO.tieneReservas(id)) {
            throw new OperacionNoPermitidaException("No se puede eliminar al cliente "
                    + cliente.getNombre() + " " + cliente.getApellidos()
                    + " porque tiene reservas registradas.");
        }

        clienteDAO.eliminar(id);
    }

    // ---------- Consultas de habitaciones ----------

    /** Todas las habitaciones de un hotel, en orden de alta. */
    public List<Habitacion> listarHabitacionesHotel(int idHotel)
            throws ElementoNoEncontradoException, PersistenciaException {
        hotelDAO.buscarPorId(idHotel);
        return habitacionDAO.listarPorHotel(idHotel);
    }

    /**
     * Habitaciones de un hotel libres entre dos fechas. La disponibilidad la
     * calcula la base de datos (HabitacionDAO.buscarDisponibles), con la
     * misma regla que Habitacion.estaDisponible().
     */
    public List<Habitacion> buscarHabitacionesDisponibles(int idHotel,
            LocalDate entrada, LocalDate salida)
            throws ElementoNoEncontradoException, DatosInvalidosException,
            PersistenciaException {
        if (entrada == null || salida == null || !salida.isAfter(entrada)) {
            throw new DatosInvalidosException("Las fechas no son válidas.");
        }
        hotelDAO.buscarPorId(idHotel);
        return habitacionDAO.buscarDisponibles(idHotel, entrada, salida);
    }

    /**
     * Habitaciones libres entre dos fechas en las que caben al menos ese
     * número de personas (filtro por número de personas del caso práctico).
     */
    public List<Habitacion> buscarHabitacionesDisponibles(int idHotel,
            LocalDate entrada, LocalDate salida, int personas)
            throws ElementoNoEncontradoException, DatosInvalidosException,
            PersistenciaException {
        if (personas <= 0) {
            throw new DatosInvalidosException("El número de personas debe ser positivo.");
        }

        List<Habitacion> resultado = new ArrayList<>();
        for (Habitacion habitacion : buscarHabitacionesDisponibles(idHotel, entrada, salida)) {
            if (habitacion.getCapacidad() >= personas) {
                resultado.add(habitacion);
            }
        }
        return resultado;
    }

    /** Número de habitaciones de un hotel libres entre dos fechas. */
    public int contarHabitacionesDisponibles(int idHotel, LocalDate entrada, LocalDate salida)
            throws ElementoNoEncontradoException, DatosInvalidosException,
            PersistenciaException {
        return buscarHabitacionesDisponibles(idHotel, entrada, salida).size();
    }

    /**
     * Habitaciones de un hotel de una categoría (Estandar, Superior o Suite).
     *
     * Método genérico: la categoría se pasa como la propia clase hija
     * (por ejemplo Suite.class) y el resultado ya sale con ese tipo
     * (List<Suite>). Como la categoría es una clase de la herencia y no
     * un enumerado, se filtra con isInstance en lugar de comparar un atributo.
     */
    public <T extends Habitacion> List<T> listarHabitacionesPorCategoria(int idHotel,
            Class<T> categoria) throws ElementoNoEncontradoException, PersistenciaException {
        if (categoria == null) {
            throw new IllegalArgumentException("La categoría no puede ser nula.");
        }

        List<T> resultado = new ArrayList<>();
        for (Habitacion habitacion : listarHabitacionesHotel(idHotel)) {
            if (categoria.isInstance(habitacion)) {
                resultado.add(categoria.cast(habitacion));
            }
        }
        return resultado;
    }

    // ---------- Relaciones entre objetos ----------
    // Los DAO devuelven cada objeto solo con sus datos; aquí se añaden los
    // objetos relacionados cuando hacen falta. Se usan los métodos de paquete
    // del modelo (agregarHabitacion, agregarReserva), que solo puede llamar Datos.

    /** Añade al hotel sus habitaciones guardadas. */
    private void cargarHabitaciones(Hotel hotel) throws PersistenciaException {
        try {
            for (Habitacion habitacion : habitacionDAO.listarPorHotel(hotel.getId())) {
                hotel.agregarHabitacion(habitacion);
            }
        } catch (ElementoDuplicadoException e) {
            // No debería pasar: la base de datos no admite números repetidos en un hotel
            throw new PersistenciaException("El hotel con ID " + hotel.getId()
                    + " tiene habitaciones repetidas en la base de datos.", e);
        }
    }

    /** Añade al cliente sus reservas guardadas. */
    private void cargarReservas(Cliente cliente) throws PersistenciaException {
        for (Reserva reserva : reservaDAO.buscarPorCliente(cliente.getId())) {
            cliente.agregarReserva(reserva);
        }
    }

    private List<Cliente> conReservas(List<Cliente> clientes) throws PersistenciaException {
        for (Cliente cliente : clientes) {
            cargarReservas(cliente);
        }
        return clientes;
    }

    private List<Hotel> conHabitaciones(List<Hotel> hoteles) throws PersistenciaException {
        for (Hotel hotel : hoteles) {
            cargarHabitaciones(hotel);
        }
        return hoteles;
    }

    private static Set<Integer> idsDe(List<Habitacion> habitaciones) {
        Set<Integer> ids = new HashSet<>();
        for (Habitacion habitacion : habitaciones) {
            ids.add(habitacion.getId());
        }
        return ids;
    }
}
