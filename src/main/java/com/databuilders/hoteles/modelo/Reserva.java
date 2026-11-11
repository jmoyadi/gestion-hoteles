
package com.databuilders.hoteles.modelo;

import com.databuilders.hoteles.excepciones.DatosInvalidosException;
import com.databuilders.hoteles.excepciones.OperacionNoPermitidaException;

import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;

/**
 * Representa una reserva de la cadena hotelera.
 *
 * Contiene los datos básicos necesarios para
 * identificar y consultar las reservas.
 *
 * Es final (no admite subclases): el constructor llama a calcularImporte()
 * y así ninguna subclase puede cambiar ese cálculo antes de terminar de construirse.
 *
 * Atributos de relación, validaciones y modificación de la reserva añadidos
 * con ayuda de IA (Claude).
 */
public final class Reserva implements Identificable {

    // Atributos privados de Reserva
    private int id;
    private LocalDate fechaEntrada;
    private LocalDate fechaSalida;
    private int numPersonas;
    private double importe;
    private EstadoReserva estado;

    // Relaciones (líneas del diagrama de clases)
    // Cliente 1 —realiza— 0..* Reserva: cliente que hace la reserva
    private Cliente cliente;
    // Hotel 1 —recibe— 0..* Reserva: hotel de la reserva
    private Hotel hotel;
    // Reserva 0..* —incluye— 1..* Habitacion: habitaciones reservadas
    private List<Habitacion> habitaciones = new ArrayList<>();

    /**
     * Crea una reserva nuevo, todavía sin guardar: el id es 0 hasta que se guarda
     * en la base de datos, que lo genera (AUTO_INCREMENT), y Datos lo asigna
     * con asignarId(). Es el constructor de las altas.
     *
     * Constructor sin id añadido con ayuda de IA (Claude) en el Producto 3.
     */
    public Reserva(LocalDate fechaEntrada, LocalDate fechaSalida,
                   int numPersonas, Cliente cliente, Hotel hotel,
                   List<Habitacion> habitaciones) throws DatosInvalidosException {

        if (cliente == null || hotel == null) {
            throw new DatosInvalidosException(
                    "La reserva debe tener un cliente y un hotel.");
        }

        // Reglas comunes con la modificación de la reserva
        validar(fechaEntrada, fechaSalida, numPersonas, hotel, habitaciones);

        this.fechaEntrada = fechaEntrada;
        this.fechaSalida = fechaSalida;
        this.numPersonas = numPersonas;
        this.cliente = cliente;
        this.hotel = hotel;
        this.habitaciones = new ArrayList<>(habitaciones);
        this.estado = EstadoReserva.CONFIRMADA;

        this.importe = calcularImporte();
    }

    /**
     * Crea una reserva nueva con un id ya conocido. Valida lo mismo que el
     * constructor sin id y además el id.
     */
    public Reserva(int id, LocalDate fechaEntrada, LocalDate fechaSalida,
                   int numPersonas, Cliente cliente, Hotel hotel,
                   List<Habitacion> habitaciones) throws DatosInvalidosException {
        this(fechaEntrada, fechaSalida, numPersonas, cliente, hotel, habitaciones);
        if (id <= 0) {
            throw new DatosInvalidosException("El ID debe ser positivo.");
        }
        this.id = id;
    }

    /**
     * Reconstruye una reserva que ya está guardada en la base de datos.
     * Lo usa ReservaDAOJdbc al leer.
     *
     * Se diferencia del constructor anterior en que recibe el estado y el
     * importe guardados (una reserva leída puede estar cancelada, y su importe
     * es el que se calculó al crearla) y en que no comprueba que las
     * habitaciones sean del hotel ni la capacidad: eso ya se comprobó al
     * guardarla (procedimiento crear_reserva), y el hotel leído no trae
     * cargadas sus habitaciones. Sí comprueba los datos básicos, para no
     * crear un objeto inválido si la base de datos tuviera algo incorrecto.
     *
     * Constructor añadido con ayuda de IA (Claude) en el Producto 3.
     */
    public Reserva(int id, LocalDate fechaEntrada, LocalDate fechaSalida, int numPersonas,
                   double importe, EstadoReserva estado, Cliente cliente, Hotel hotel,
                   List<Habitacion> habitaciones) throws DatosInvalidosException {

        if (id <= 0) {
            throw new DatosInvalidosException("El ID debe ser positivo.");
        }
        if (cliente == null || hotel == null || estado == null) {
            throw new DatosInvalidosException(
                    "La reserva debe tener un cliente, un hotel y un estado.");
        }
        if (fechaEntrada == null || fechaSalida == null || !fechaSalida.isAfter(fechaEntrada)) {
            throw new DatosInvalidosException(
                    "La fecha de salida debe ser posterior a la entrada.");
        }
        if (numPersonas <= 0) {
            throw new DatosInvalidosException("El número de personas debe ser positivo.");
        }
        if (habitaciones == null || habitaciones.isEmpty()) {
            throw new DatosInvalidosException(
                    "La reserva debe incluir al menos una habitación.");
        }

        this.id = id;
        this.fechaEntrada = fechaEntrada;
        this.fechaSalida = fechaSalida;
        this.numPersonas = numPersonas;
        this.importe = importe;
        this.estado = estado;
        this.cliente = cliente;
        this.hotel = hotel;
        this.habitaciones = new ArrayList<>(habitaciones);
    }

    /**
     * Reglas que deben cumplir los datos de una reserva, tanto al crearla
     * como al modificarla (nota del diagrama de clases). Están en un solo
     * método para no escribirlas dos veces.
     */
    private static void validar(LocalDate fechaEntrada, LocalDate fechaSalida,
                                int numPersonas, Hotel hotel,
                                List<Habitacion> habitaciones) throws DatosInvalidosException {
        if (fechaEntrada == null || fechaSalida == null) {
            throw new DatosInvalidosException("Las fechas son obligatorias.");
        }
        if (!fechaSalida.isAfter(fechaEntrada)) {
            throw new DatosInvalidosException(
                    "La fecha de salida debe ser posterior a la entrada.");
        }
        if (numPersonas <= 0) {
            throw new DatosInvalidosException(
                    "El número de personas debe ser positivo.");
        }
        if (habitaciones == null || habitaciones.isEmpty()) {
            throw new DatosInvalidosException(
                    "La reserva debe incluir al menos una habitación.");
        }

        // Ninguna habitación repetida (un Set no admite duplicados)
        if (new HashSet<>(habitaciones).size() != habitaciones.size()) {
            throw new DatosInvalidosException(
                    "La reserva incluye una habitación repetida.");
        }

        // Todas las habitaciones pertenecen al hotel de la reserva (nota del diagrama)
        // y se suma su capacidad para comprobar el número de personas
        List<Habitacion> delHotel = hotel.getHabitaciones();
        int capacidadTotal = 0;
        for (Habitacion habitacion : habitaciones) {
            if (habitacion == null) {
                throw new IllegalArgumentException("La lista contiene una habitación nula.");
            }
            if (!delHotel.contains(habitacion)) {
                throw new DatosInvalidosException("La habitación " + habitacion.getNumero()
                        + " no pertenece al hotel " + hotel.getNombre() + ".");
            }
            capacidadTotal += habitacion.getCapacidad();
        }

        // numPersonas <= suma de capacidades (nota del diagrama)
        if (numPersonas > capacidadTotal) {
            throw new DatosInvalidosException("Las habitaciones elegidas admiten "
                    + capacidadTotal + " personas y la reserva es para " + numPersonas + ".");
        }
    }

    /**
     * Comprueba que la reserva se puede modificar con estos datos, sin cambiar
     * nada: solo las reservas confirmadas y con las mismas reglas que al crearla.
     * Visibilidad de paquete: la usa Datos antes de comprobar la disponibilidad.
     */
    void comprobarModificacion(LocalDate nuevaEntrada, LocalDate nuevaSalida,
                               int nuevasPersonas, List<Habitacion> nuevasHabitaciones)
            throws DatosInvalidosException, OperacionNoPermitidaException {
        if (estado != EstadoReserva.CONFIRMADA) {
            throw new OperacionNoPermitidaException(
                    "Solo se pueden modificar reservas confirmadas.");
        }
        validar(nuevaEntrada, nuevaSalida, nuevasPersonas, hotel, nuevasHabitaciones);
    }

    /**
     * Cambia fechas, número de personas y habitaciones, y recalcula el importe
     * (en el diagrama de casos de uso, Modificar reserva incluye Calcular
     * importe). El cliente y el hotel no cambian: otro hotel u otro cliente
     * sería una reserva distinta.
     * Visibilidad de paquete: solo la llama Datos, que antes comprueba la
     * disponibilidad y actualiza las habitaciones.
     */
    void modificar(LocalDate nuevaEntrada, LocalDate nuevaSalida,
                   int nuevasPersonas, List<Habitacion> nuevasHabitaciones)
            throws DatosInvalidosException, OperacionNoPermitidaException {
        comprobarModificacion(nuevaEntrada, nuevaSalida, nuevasPersonas, nuevasHabitaciones);

        this.fechaEntrada = nuevaEntrada;
        this.fechaSalida = nuevaSalida;
        this.numPersonas = nuevasPersonas;
        this.habitaciones = new ArrayList<>(nuevasHabitaciones);
        this.importe = calcularImporte();
    }

    /**
     * Pone el id que ha generado la base de datos a un objeto creado sin id.
     * Visibilidad de paquete: solo lo llama Datos, justo después de guardar
     * el objeto, para que nadie de fuera del modelo pueda cambiar un id.
     */
    void asignarId(int id) {
        if (this.id != 0) {
            throw new IllegalStateException("El ID ya está asignado.");
        }
        if (id <= 0) {
            throw new IllegalArgumentException("El ID debe ser positivo.");
        }
        this.id = id;
    }

    public long calcularNoches() {
        return ChronoUnit.DAYS.between(fechaEntrada, fechaSalida);
    }

    public double calcularImporte() {
        long noches = calcularNoches();
        double total = 0;

        for (Habitacion habitacion : habitaciones) {
            total += habitacion.getPrecioNoche() * noches;
        }

        return total;
    }

    public void cancelar() throws OperacionNoPermitidaException {
        if (estado == EstadoReserva.CANCELADA) {
            throw new OperacionNoPermitidaException(
                    "La reserva ya está cancelada.");
        }
        if (estado == EstadoReserva.FINALIZADA) {
            throw new OperacionNoPermitidaException(
                    "No se puede cancelar una reserva finalizada.");
        }

        estado = EstadoReserva.CANCELADA;
    }

    @Override
    public int getId() {
        return id;
    }

    public LocalDate getFechaEntrada() {
        return fechaEntrada;
    }

    public LocalDate getFechaSalida() {
        return fechaSalida;
    }

    public int getNumPersonas() {
        return numPersonas;
    }

    public double getImporte() {
        return importe;
    }

    public EstadoReserva getEstado() {
        return estado;
    }

    public Cliente getCliente() {
        return cliente;
    }

    public Hotel getHotel() {
        return hotel;
    }

    public List<Habitacion> getHabitaciones() {
        return new ArrayList<>(habitaciones);
    }

    /**
     * Texto legible de la reserva. Del cliente y del hotel solo se muestra el
     * nombre: imprimir el objeto entero provocaría un bucle infinito, porque el
     * cliente también conoce sus reservas.
     *
     * Se usan "-" y "EUR" en lugar de la flecha y del símbolo del euro, que
     * la consola de Windows no muestra (salen como "?").
     */
    @Override
    public String toString() {
        return String.format("[%d] %s - %s (%d noches) · %s %s · %s · %d hab. · %d pers. · %.2f EUR · %s",
                id, fechaEntrada, fechaSalida, calcularNoches(),
                cliente.getNombre(), cliente.getApellidos(), hotel.getNombre(),
                habitaciones.size(), numPersonas, importe, estado);
    }
}
