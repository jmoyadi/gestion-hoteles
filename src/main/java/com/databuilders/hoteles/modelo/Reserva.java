
package com.databuilders.hoteles.modelo;

import com.databuilders.hoteles.excepciones.DatosInvalidosException;
import com.databuilders.hoteles.excepciones.OperacionNoPermitidaException;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.JoinTable;
import jakarta.persistence.ManyToMany;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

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
 * Hasta el Producto 3 era final, para que ninguna subclase pudiera cambiar
 * calcularImporte(), que llama el constructor. En el Producto 4 deja de serlo
 * porque JPA no admite entidades final (Hibernate crea subclases para cargar
 * datos bajo demanda). El proyecto no define subclases de Reserva.
 *
 * Atributos de relación, validaciones y modificación de la reserva añadidos
 * con ayuda de IA (Claude).
 *
 * Producto 4: entidad JPA de la tabla reserva, con sus relaciones:
 * - @ManyToOne hacia Cliente y Hotel (claves foráneas cliente_id y hotel_id);
 * - @ManyToMany hacia Habitacion a través de la tabla intermedia
 *   reserva_habitacion (relación N:M).
 * Mapeo JPA añadido con ayuda de IA (Claude) en el Producto 4.
 */
@Entity
@Table(name = "reserva")
public class Reserva implements Identificable {

    // Atributos privados de Reserva
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private int id;

    @Column(name = "fecha_entrada", nullable = false)
    private LocalDate fechaEntrada;

    @Column(name = "fecha_salida", nullable = false)
    private LocalDate fechaSalida;

    @Column(name = "num_personas", nullable = false)
    private int numPersonas;

    // DECIMAL(10,2) en MySQL y double en Java, como el precio de Habitacion
    @Column(name = "importe", nullable = false, columnDefinition = "DECIMAL(10,2)")
    private double importe;

    // STRING: se guarda el nombre del valor ('CONFIRMADA'...), no su posición
    // (ORDINAL), que cambiaría si alguien reordenara el enum. La columna es un
    // ENUM de MySQL: columnDefinition lo indica para la validación del esquema.
    @Enumerated(EnumType.STRING)
    @Column(name = "estado", nullable = false,
            columnDefinition = "ENUM('CONFIRMADA','CANCELADA','FINALIZADA')")
    private EstadoReserva estado;

    // Relaciones (líneas del diagrama de clases)
    // Cliente 1 —realiza— 0..* Reserva: cliente que hace la reserva
    // Carga inmediata (EAGER, la de @ManyToOne por defecto): una reserva
    // siempre se muestra con el nombre de su cliente y de su hotel.
    // Sin cascade: guardar una reserva no crea ni modifica clientes ni hoteles.
    @ManyToOne(optional = false)
    @JoinColumn(name = "cliente_id", nullable = false)
    private Cliente cliente;

    // Hotel 1 —recibe— 0..* Reserva: hotel de la reserva
    @ManyToOne(optional = false)
    @JoinColumn(name = "hotel_id", nullable = false)
    private Hotel hotel;

    // Reserva 0..* —incluye— 1..* Habitacion: habitaciones reservadas
    // Relación N:M con la tabla intermedia reserva_habitacion. Carga perezosa
    // (LAZY, la de @ManyToMany por defecto): los DAO la cargan con JOIN FETCH
    // en sus consultas, para no hacer una consulta extra por cada reserva.
    @ManyToMany
    @JoinTable(name = "reserva_habitacion",
            joinColumns = @JoinColumn(name = "reserva_id"),
            inverseJoinColumns = @JoinColumn(name = "habitacion_id"))
    private List<Habitacion> habitaciones = new ArrayList<>();

    /**
     * Constructor sin argumentos que exige JPA para crear el objeto al leer
     * una fila. protected: el resto de la aplicación debe usar los
     * constructores que validan los datos.
     */
    protected Reserva() {
    }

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

        // Método privado y no calcularImporte(): al no ser final la clase
        // (JPA), una subclase podría redefinir calcularImporte() y el
        // constructor llamaría a su versión antes de terminar de construirse.
        this.importe = importeSegunHabitaciones();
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
        if (this.id == id) {
            // Con JPA, persist() ya ha puesto el id en el objeto al guardarlo:
            // no hay nada que hacer (añadido en el Producto 4).
            return;
        }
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
        return importeSegunHabitaciones();
    }

    /** Precio por noche de cada habitación por el número de noches. */
    private double importeSegunHabitaciones() {
        long noches = ChronoUnit.DAYS.between(fechaEntrada, fechaSalida);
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
