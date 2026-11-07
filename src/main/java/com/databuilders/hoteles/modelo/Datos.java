package com.databuilders.hoteles.modelo;

import com.databuilders.hoteles.excepciones.DatosInvalidosException;
import com.databuilders.hoteles.excepciones.ElementoDuplicadoException;
import com.databuilders.hoteles.excepciones.ElementoNoEncontradoException;
import com.databuilders.hoteles.excepciones.HabitacionNoDisponibleException;
import com.databuilders.hoteles.excepciones.OperacionNoPermitidaException;

import java.time.LocalDate;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/**
 * Contiene todos los datos de la aplicación y las operaciones sobre ellos (MVC).
 *
 * Los clientes y los hoteles se guardan en dos repositorios genéricos
 * (Repositorio<T>), que se encargan de guardar y buscar por id. Las reservas
 * se guardan solo en la lista de cada Cliente, para no tenerlas duplicadas
 * (corrección del consultor en el P2); cuando hace falta verlas todas se
 * recorren los clientes con obtenerTodasLasReservas(). Datos se
 * queda con las reglas de negocio (por ejemplo, que el cliente de una
 * reserva esté registrado o que las habitaciones estén libres).
 *
 * Datos es la única puerta de entrada para dar de alta reservas y
 * habitaciones: así se comprueban las reglas que afectan a toda la cadena
 * y las listas que se guardan en dos sitios no pueden contradecirse.
 *
 * Gestión de excepciones propias, uso de la clase genérica Repositorio y
 * alta de habitaciones añadidos con ayuda de IA (Claude).
 */
public class Datos {

    private final Repositorio<Cliente> clientes = new Repositorio<>("un cliente");
    private final Repositorio<Hotel> hoteles = new Repositorio<>("un hotel");

    /**
     * Junta las reservas de todos los clientes. Es la única forma de ver
     * todas las reservas, porque ya no hay un repositorio propio de reservas.
     */
    private List<Reserva> obtenerTodasLasReservas() {
        List<Reserva> resultado = new ArrayList<>();

        for (Cliente cliente : clientes.listar()) {
            resultado.addAll(cliente.getReservas());
        }

        return resultado;
    }

    // ---------- Altas ----------

    public void agregarCliente(Cliente cliente) throws ElementoDuplicadoException {
        if (cliente == null) {
            throw new IllegalArgumentException("El cliente no puede ser nulo.");
        }
        clientes.agregar(cliente);
    }

    public void agregarHotel(Hotel hotel) throws ElementoDuplicadoException {
        if (hotel == null) {
            throw new IllegalArgumentException("El hotel no puede ser nulo.");
        }
        hoteles.agregar(hotel);
    }

    /**
     * Añade una habitación al hotel indicado.
     * El id de habitación es único en toda la cadena (se comprueba aquí,
     * porque solo Datos conoce todos los hoteles); el número de puerta solo
     * tiene que ser único dentro del hotel (lo comprueba Hotel).
     */
    public void agregarHabitacion(int idHotel, Habitacion habitacion)
            throws ElementoNoEncontradoException, ElementoDuplicadoException {
        if (habitacion == null) {
            throw new IllegalArgumentException("La habitación no puede ser nula.");
        }

        Hotel hotel = hoteles.buscarPorId(idHotel);

        for (Hotel otro : hoteles.listar()) {
            if (otro.tieneHabitacion(habitacion.getId())) {
                throw new ElementoDuplicadoException("Ya existe una habitación con el ID "
                        + habitacion.getId() + " en el hotel " + otro.getNombre() + ".");
            }
        }

        hotel.agregarHabitacion(habitacion);
    }

    /**
     * Registra una reserva después de comprobar las reglas que dependen del
     * estado del sistema. Todo se comprueba ANTES de registrar nada, para que
     * un error no deje la reserva registrada a medias.
     */
    public void agregarReserva(Reserva reserva) throws ElementoDuplicadoException,
            ElementoNoEncontradoException, HabitacionNoDisponibleException,
            DatosInvalidosException {
        if (reserva == null) {
            throw new IllegalArgumentException("La reserva no puede ser nula.");
        }

        for (Reserva existente : obtenerTodasLasReservas()) {
            if (existente.getId() == reserva.getId()) {
                throw new ElementoDuplicadoException(
                        "Ya existe una reserva con el ID " + reserva.getId() + ".");
            }
        }

        // El cliente y el hotel tienen que ser los mismos objetos dados de alta
        // (contiene() exige el mismo objeto, no solo el mismo id)
        if (!clientes.contiene(reserva.getCliente())) {
            throw new ElementoNoEncontradoException(
                    "El cliente de la reserva no está registrado.");
        }
        if (!hoteles.contiene(reserva.getHotel())) {
            throw new ElementoNoEncontradoException(
                    "El hotel de la reserva no está registrado.");
        }

        // Todas las habitaciones libres en esas fechas
        for (Habitacion habitacion : reserva.getHabitaciones()) {
            if (!habitacion.estaDisponible(reserva.getFechaEntrada(), reserva.getFechaSalida())) {
                throw new HabitacionNoDisponibleException("La habitación "
                        + habitacion.getNumero() + " ya está reservada en esas fechas.");
            }
        }

        // Solo si todo es correcto se registra la reserva
        reserva.getCliente().agregarReserva(reserva);
        // La habitación también guarda la reserva para poder calcular su disponibilidad
        for (Habitacion habitacion : reserva.getHabitaciones()) {
            habitacion.agregarReserva(reserva);
        }
    }

    // ---------- Operaciones sobre reservas ----------

    /**
     * Cancela una reserva.
     *
     * Pasa por Datos, como el resto de operaciones del modelo, para que la
     * vista y el controlador no cambien el estado de los objetos por su cuenta.
     * En el Producto 3 será aquí donde se guarde el cambio en la base de datos.
     *
     * No hace falta tocar las habitaciones: estaDisponible() ya ignora las
     * reservas canceladas, así que quedan libres para esas fechas.
     */
    public void cancelarReserva(int idReserva)
            throws ElementoNoEncontradoException, OperacionNoPermitidaException {
        buscarReservaPorId(idReserva).cancelar();
    }

    /**
     * Modifica las fechas, el número de personas y las habitaciones de una
     * reserva confirmada, y recalcula su importe. El cliente y el hotel no cambian.
     *
     * Todo se comprueba ANTES de cambiar nada (igual que en agregarReserva):
     * si algo falla, la reserva y las habitaciones se quedan como estaban.
     * 1. La reserva existe y está confirmada; los datos cumplen las reglas.
     * 2. Las habitaciones son del hotel de la reserva.
     * 3. Están libres en las nuevas fechas, sin contar la propia reserva.
     * Después se actualizan las habitaciones que salen y las que entran, para
     * que estaDisponible() siga dando resultados correctos.
     */
    public void modificarReserva(int idReserva, LocalDate nuevaEntrada, LocalDate nuevaSalida,
                                 int nuevasPersonas, List<Integer> idsHabitaciones)
            throws ElementoNoEncontradoException, OperacionNoPermitidaException,
            DatosInvalidosException, HabitacionNoDisponibleException {
        Reserva reserva = buscarReservaPorId(idReserva);

        // Habitaciones nuevas, buscadas dentro del hotel de la reserva
        List<Habitacion> nuevas = new ArrayList<>();
        if (idsHabitaciones != null) {
            for (int idHabitacion : idsHabitaciones) {
                nuevas.add(reserva.getHotel().buscarHabitacion(idHabitacion));
            }
        }

        // Estado y reglas de la reserva (fechas, personas, repetidas, capacidad)
        reserva.comprobarModificacion(nuevaEntrada, nuevaSalida, nuevasPersonas, nuevas);

        // Disponibilidad en las nuevas fechas, ignorando esta misma reserva
        for (Habitacion habitacion : nuevas) {
            if (!habitacion.estaDisponible(nuevaEntrada, nuevaSalida, reserva)) {
                throw new HabitacionNoDisponibleException("La habitación "
                        + habitacion.getNumero() + " ya está reservada en esas fechas.");
            }
        }

        // Solo si todo es correcto se aplican los cambios
        for (Habitacion anterior : reserva.getHabitaciones()) {
            if (!nuevas.contains(anterior)) {
                anterior.quitarReserva(reserva);
            }
        }
        reserva.modificar(nuevaEntrada, nuevaSalida, nuevasPersonas, nuevas);
        for (Habitacion habitacion : nuevas) {
            habitacion.agregarReserva(reserva);
        }
    }

    // ---------- Búsquedas por id ----------
    // Lanzan ElementoNoEncontradoException en lugar de devolver null
    // (evita NullPointerException en quien las llama).

    public Cliente buscarClientePorId(int id) throws ElementoNoEncontradoException {
        return clientes.buscarPorId(id);
    }

    public Hotel buscarHotelPorId(int id) throws ElementoNoEncontradoException {
        return hoteles.buscarPorId(id);
    }

    public Reserva buscarReservaPorId(int id) throws ElementoNoEncontradoException {
        for (Reserva reserva : obtenerTodasLasReservas()) {
            if (reserva.getId() == id) {
                return reserva;
            }
        }

        throw new ElementoNoEncontradoException("No se ha encontrado una reserva con ID " + id + ".");
    }
    // ---------- Listados (en orden de alta, no modificables) ----------

    public List<Cliente> listarClientes() {
        return clientes.listar();
    }

    public List<Hotel> listarHoteles() {
        return hoteles.listar();
    }

    /**
     * Todas las reservas, ordenadas por fecha de entrada (el caso práctico
     * pide resultados ordenados). Se ordena una copia: el repositorio
     * mantiene el orden de alta.
     */
    public List<Reserva> listarReservas() {
        return ordenar(obtenerTodasLasReservas());
    }

    // ---------- Búsquedas por criterio ----------

    public List<Cliente> buscarClientesPorNombre(String texto) {
        if (texto == null || texto.isBlank()) {
            return new ArrayList<>();
        }
        String busqueda = texto.trim().toLowerCase();
        return clientes.filtrar(cliente ->
                cliente.getNombre().toLowerCase().contains(busqueda)
                        || cliente.getApellidos().toLowerCase().contains(busqueda));
    }

    public List<Hotel> buscarHotelesPorCiudad(String ciudad) {
        if (ciudad == null || ciudad.isBlank()) {
            return new ArrayList<>();
        }
        String busqueda = ciudad.trim();
        return hoteles.filtrar(hotel -> hotel.getCiudad().equalsIgnoreCase(busqueda));
    }

    /**
     * Reservas de un cliente. Se leen de la lista del propio cliente
     * (getReservas() del diagrama), que es la única fuente para este dato.
     * Lanza una excepción si el cliente no existe, para distinguir
     * "no tiene reservas" de "ese cliente no existe".
     * Es también la búsqueda de reservas por cliente (no se duplica).
     */
    public List<Reserva> consultarReservasCliente(int idCliente)
            throws ElementoNoEncontradoException {
        return ordenar(clientes.buscarPorId(idCliente).getReservas());
    }

    /**
     * Reservas de un hotel. Lanza una excepción si el hotel no existe,
     * igual que la búsqueda por cliente.
     */
    public List<Reserva> buscarReservasPorHotel(int idHotel)
            throws ElementoNoEncontradoException {
        Hotel hotel = hoteles.buscarPorId(idHotel);

        List<Reserva> resultado = obtenerTodasLasReservas();
        resultado.removeIf(reserva -> reserva.getHotel() != hotel);

        return ordenar(resultado);
    }

    /** Reservas cuya fecha de entrada es exactamente la indicada. */
    public List<Reserva> buscarReservasPorFechaEntrada(LocalDate fecha) {
        if (fecha == null) {
            throw new IllegalArgumentException("La fecha no puede ser nula.");
        }

        List<Reserva> resultado = obtenerTodasLasReservas();
        resultado.removeIf(reserva -> !reserva.getFechaEntrada().equals(fecha));

        return ordenar(resultado);
    }

    /** Reservas cuya fecha de salida es exactamente la indicada. */
    public List<Reserva> buscarReservasPorFechaSalida(LocalDate fecha) {
        if (fecha == null) {
            throw new IllegalArgumentException("La fecha no puede ser nula.");
        }

        List<Reserva> resultado = obtenerTodasLasReservas();
        resultado.removeIf(reserva -> !reserva.getFechaSalida().equals(fecha));

        return ordenar(resultado);
    }

    /** Reservas en un estado (confirmada, cancelada o finalizada). */
    public List<Reserva> buscarReservasPorEstado(EstadoReserva estado) {
        if (estado == null) {
            throw new IllegalArgumentException("El estado no puede ser nulo.");
        }

        List<Reserva> resultado = obtenerTodasLasReservas();
        resultado.removeIf(reserva -> reserva.getEstado() != estado);

        return ordenar(resultado);
    }

    /**
     * Ordena las reservas por fecha de entrada y, si coincide, por id, para
     * que todas las búsquedas muestren los resultados en el mismo orden
     * (el caso práctico pide resultados ordenados y comprensibles).
     */
    private List<Reserva> ordenar(List<Reserva> lista) {
        lista.sort(Comparator.comparing(Reserva::getFechaEntrada)
                .thenComparing(Reserva::getId));
        return lista;
    }

        // ---------- Modificar y eliminar clientes ----------

    /**
     * Cambia los datos de un cliente. Primero se validan todos los datos
     * nuevos con un objeto temporal: si alguno es incorrecto se lanza la
     * excepción y el cliente se queda como estaba, sin cambios a medias.
     */
    public void modificarCliente(int id, String nombre, String apellidos, String email)
            throws ElementoNoEncontradoException, DatosInvalidosException {
        Cliente cliente = clientes.buscarPorId(id);

        Cliente validado = new Cliente(id, nombre, apellidos, email);

        cliente.setNombre(validado.getNombre());
        cliente.setApellidos(validado.getApellidos());
        cliente.setEmail(validado.getEmail());
    }

    /**
     * Elimina un cliente. Solo se permite si no tiene ninguna reserva, ni
     * siquiera cancelada: es la misma restricción que pondrá la base de datos
     * (una reserva no puede apuntar a un cliente que ya no existe).
     */
    public void eliminarCliente(int id)
            throws ElementoNoEncontradoException, OperacionNoPermitidaException {
        Cliente cliente = clientes.buscarPorId(id);

        if (!cliente.getReservas().isEmpty()) {
            throw new OperacionNoPermitidaException("No se puede eliminar al cliente "
                    + cliente.getNombre() + " " + cliente.getApellidos()
                    + " porque tiene reservas registradas.");
        }

        clientes.eliminar(id);
    }

    // ---------- Consultas de habitaciones ----------

    /** Todas las habitaciones de un hotel, en orden de alta. */
    public List<Habitacion> listarHabitacionesHotel(int idHotel)
            throws ElementoNoEncontradoException {
        return hoteles.buscarPorId(idHotel).getHabitaciones();
    }

    /** Habitaciones de un hotel libres entre dos fechas. */
    public List<Habitacion> buscarHabitacionesDisponibles(int idHotel,
            LocalDate entrada, LocalDate salida)
            throws ElementoNoEncontradoException, DatosInvalidosException {
        return hoteles.buscarPorId(idHotel).getHabitacionesDisponibles(entrada, salida);
    }

    /**
     * Habitaciones libres entre dos fechas en las que caben al menos ese
     * número de personas (filtro por número de personas del caso práctico).
     */
    public List<Habitacion> buscarHabitacionesDisponibles(int idHotel,
            LocalDate entrada, LocalDate salida, int personas)
            throws ElementoNoEncontradoException, DatosInvalidosException {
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
            throws ElementoNoEncontradoException, DatosInvalidosException {
        return hoteles.buscarPorId(idHotel).contarHabitacionesDisponibles(entrada, salida);
    }

    /**
     * Habitaciones de un hotel de una categoría (Estandar, Superior o Suite).
     *
     * Método genérico: la categoría se pasa como la propia clase hija
     * (por ejemplo Suite.class) y el resultado ya sale con ese tipo
     * (List<Suite>). Como la categoría ahora es una clase de la herencia y no
     * un enumerado, se filtra con isInstance en lugar de comparar un atributo.
     */
    public <T extends Habitacion> List<T> listarHabitacionesPorCategoria(int idHotel,
            Class<T> categoria) throws ElementoNoEncontradoException {
        if (categoria == null) {
            throw new IllegalArgumentException("La categoría no puede ser nula.");
        }

        List<T> resultado = new ArrayList<>();
        for (Habitacion habitacion : hoteles.buscarPorId(idHotel).getHabitaciones()) {
            if (categoria.isInstance(habitacion)) {
                resultado.add(categoria.cast(habitacion));
            }
        }
        return resultado;
    }
}
