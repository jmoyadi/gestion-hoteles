package com.databuilders.hoteles.modelo;

import com.databuilders.hoteles.excepciones.DatosInvalidosException;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

/**
 * Representa una habitación de un hotel.
 *
 * CLASE PADRE de los diferentes tipos de habitación:
 * Estandar, Superior y Suite.
 *
 * Contiene los atributos comunes a todas las habitaciones.
 *
 * Es ABSTRACTA: no se puede crear una habitación genérica,
 * solo de un tipo concreto (Estandar, Superior o Suite).
 *
 * estaDisponible() y la lista de reservas corregidos con ayuda de IA (Claude).
 */
public abstract class Habitacion implements Identificable {

    // Atributos privados comunes a todas las habitaciones.
    // El número y la capacidad se fijan en el alta y no tienen setter: si se
    // cambiaran después, podría haber dos habitaciones con el mismo número en
    // un hotel o reservas con más personas que la capacidad, porque esas
    // reglas solo se comprueban al dar de alta la habitación y la reserva.
    // El precio sí se puede cambiar: el importe queda guardado en cada reserva.
    private int id;
    private int numero;
    private int capacidad;
    private double precioNoche;

    // Relaciones (líneas del diagrama de clases)
    // Reserva 0..* —incluye— 1..* Habitacion: reservas en las que está esta habitación.
    // La asociación no tiene flecha en el diagrama, así que se puede recorrer en los
    // dos sentidos; la habitación necesita conocer sus reservas para saber si está libre.
    private final List<Reserva> reservas = new ArrayList<>();

    /**
     * Crea una habitación nuevo, todavía sin guardar: el id es 0 hasta que se guarda
     * en la base de datos, que lo genera (AUTO_INCREMENT), y Datos lo asigna
     * con asignarId(). Es el constructor de las altas.
     *
     * Constructor sin id añadido con ayuda de IA (Claude) en el Producto 3.
     */
    public Habitacion(int numero, int capacidad, double precioNoche)
            throws DatosInvalidosException {
        if (numero <= 0) {
            throw new DatosInvalidosException("El número de habitación debe ser positivo.");
        }
        if (capacidad <= 0) {
            throw new DatosInvalidosException("La capacidad debe ser mayor que cero.");
        }
        if (precioNoche < 0) {
            throw new DatosInvalidosException("El precio por noche no puede ser negativo.");
        }

        this.numero = numero;
        this.capacidad = capacidad;
        this.precioNoche = precioNoche;
    }

    /**
     * Crea una habitación que ya existe, con su id (por ejemplo, al leerla de la base
     * de datos). Valida lo mismo que el constructor sin id y además el id.
     */
    public Habitacion(int id, int numero, int capacidad, double precioNoche)
            throws DatosInvalidosException {
        this(numero, capacidad, precioNoche);
        if (id <= 0) {
            throw new DatosInvalidosException("El ID debe ser positivo.");
        }
        this.id = id;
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

    @Override
    public int getId() {
        return id;
    }

    public int getNumero() {
        return numero;
    }

    public int getCapacidad() {
        return capacidad;
    }

    public double getPrecioNoche() {
        return precioNoche;
    }

    public void setPrecioNoche(double precioNoche) throws DatosInvalidosException {
        if (precioNoche < 0) {
            throw new DatosInvalidosException("El precio por noche no puede ser negativo.");
        }
        this.precioNoche = precioNoche;
    }

    /**
     * Registra una reserva que incluye esta habitación.
     * Visibilidad de paquete, para que la vista no pueda alterar la ocupación.
     * Desde el Producto 3 la disponibilidad de la aplicación la calcula la
     * base de datos (HabitacionDAO.buscarDisponibles); esta lista solo se usa
     * con objetos en memoria, como en las pruebas de ReservaTest.
     */
    void agregarReserva(Reserva reserva) {
        if (reserva == null) {
            throw new IllegalArgumentException("La reserva no puede ser nula.");
        }
        if (!reservas.contains(reserva)) {
            reservas.add(reserva);
        }
    }

    /**
     * Quita una reserva de esta habitación (cuando se modifica una reserva y
     * la habitación deja de estar incluida). Visibilidad de paquete; igual que
     * agregarReserva, solo se usa con objetos en memoria.
     */
    void quitarReserva(Reserva reserva) {
        reservas.remove(reserva);
    }

    /**
     * Indica si la habitación está libre entre dos fechas.
     *
     * Está ocupada si alguna de sus reservas NO cancelada se solapa con el
     * periodo pedido (regla de la nota del diagrama). Dos periodos se solapan
     * cuando uno empieza antes de que acabe el otro y viceversa; el día de
     * salida queda libre para una nueva entrada.
     *
     * Es un método concreto (no abstracto) porque la regla es la misma para
     * Estandar, Superior y Suite, como en el diagrama de clases.
     */
    public boolean estaDisponible(LocalDate entrada, LocalDate salida)
            throws DatosInvalidosException {
        return estaDisponible(entrada, salida, null);
    }

    /**
     * Igual que estaDisponible(entrada, salida), pero sin tener en cuenta una
     * reserva concreta. Sirve al modificar una reserva: si no se ignorara a sí
     * misma, alargarla en la misma habitación daría la habitación por ocupada.
     * Visibilidad de paquete: solo la usa Datos.
     */
    boolean estaDisponible(LocalDate entrada, LocalDate salida, Reserva reservaIgnorada)
            throws DatosInvalidosException {
        if (entrada == null || salida == null || !salida.isAfter(entrada)) {
            throw new DatosInvalidosException("Las fechas no son válidas.");
        }

        for (Reserva reserva : reservas) {
            if (reserva == reservaIgnorada) {
                continue;
            }
            boolean activa = reserva.getEstado() != EstadoReserva.CANCELADA;
            boolean seSolapa = entrada.isBefore(reserva.getFechaSalida())
                    && salida.isAfter(reserva.getFechaEntrada());
            if (activa && seSolapa) {
                return false;
            }
        }
        return true;
    }

    /**
     * Parte común del texto de una habitación. Las subclases la reutilizan
     * con super.toString() y añaden sus atributos propios.
     */
    @Override
    public String toString() {
        // El id va delante, como en Cliente, Hotel y Reserva: es el dato que se
        // pide al reservar (el número de puerta se repite entre hoteles).
        // "EUR" y no el símbolo del euro: la consola de Windows no lo muestra
        // (sale "?" con la página de códigos 850).
        return String.format("[%d] Hab. %d · %d persona(s) · %.2f EUR/noche",
                getId(), numero, capacidad, precioNoche);
    }

    /** Convierte un booleano en «sí» o «no» para mostrarlo al usuario. */
    protected static String siNo(boolean valor) {
        return valor ? "sí" : "no";
    }
}
