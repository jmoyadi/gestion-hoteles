package com.databuilders.hoteles.modelo;

import com.databuilders.hoteles.excepciones.DatosInvalidosException;
import com.databuilders.hoteles.excepciones.ElementoDuplicadoException;
import com.databuilders.hoteles.excepciones.ElementoNoEncontradoException;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.Transient;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

/**
 * Representa un hotel de la cadena hotelera.
 *
 * Contiene los datos básicos para identificar
 * cada hotel.
 *
 * Atributos de relación y uso de Repositorio para las habitaciones
 * añadidos con ayuda de IA (Claude).
 *
 * Producto 4: es una entidad JPA que se guarda en la tabla hotel (anotaciones
 * en los atributos, como en Cliente).
 * Mapeo JPA añadido con ayuda de IA (Claude) en el Producto 4.
 */
@Entity
@Table(name = "hotel")
public class Hotel implements Identificable {

    // Atributos privados de Hotel
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private int id;

    @Column(name = "nombre", nullable = false, length = 150)
    private String nombre;

    @Column(name = "ciudad", nullable = false, length = 100)
    private String ciudad;

    // Relaciones (líneas del diagrama de clases)
    // Hotel 1 ◆—tiene— 1..* Habitacion (composición): habitaciones del hotel
    // Se guardan en un Repositorio (LinkedHashMap por id), igual que en Datos
    // @Transient: JPA no sabe guardar un Repositorio (solo List, Set o Map);
    // Datos carga las habitaciones aparte, como en el Producto 3.
    @Transient
    private final Repositorio<Habitacion> habitaciones = new Repositorio<>("una habitación");

    /**
     * Constructor sin argumentos que exige JPA para crear el objeto al leer
     * una fila. protected: el resto de la aplicación debe usar los
     * constructores que validan los datos.
     */
    protected Hotel() {
    }

    /**
     * Crea un hotel nuevo, todavía sin guardar: el id es 0 hasta que se guarda
     * en la base de datos, que lo genera (AUTO_INCREMENT), y Datos lo asigna
     * con asignarId(). Es el constructor de las altas.
     *
     * Constructor sin id añadido con ayuda de IA (Claude) en el Producto 3.
     */
    public Hotel(String nombre, String ciudad) throws DatosInvalidosException {
        if (nombre == null || nombre.isBlank()) {
            throw new DatosInvalidosException("El nombre del hotel es obligatorio.");
        }
        if (ciudad == null || ciudad.isBlank()) {
            throw new DatosInvalidosException("La ciudad es obligatoria.");
        }

        this.nombre = nombre;
        this.ciudad = ciudad;
    }

    /**
     * Crea un hotel que ya existe, con su id (por ejemplo, al leerlo de la base
     * de datos). Valida lo mismo que el constructor sin id y además el id.
     */
    public Hotel(int id, String nombre, String ciudad) throws DatosInvalidosException {
        this(nombre, ciudad);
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

    /**
     * Añade una habitación a este hotel.
     * Visibilidad de paquete: solo la llama Datos, al cargar las habitaciones
     * del hotel leídas de la base de datos. Aquí se comprueba que el número de puerta no se repita en este hotel
     * (el mismo número sí puede existir en otro hotel).
     */
    void agregarHabitacion(Habitacion habitacion) throws ElementoDuplicadoException {
        if (habitacion == null) {
            throw new IllegalArgumentException("La habitación no puede ser nula.");
        }

        for (Habitacion existente : habitaciones.listar()) {
            if (existente.getNumero() == habitacion.getNumero()) {
                throw new ElementoDuplicadoException("Ya existe la habitación número "
                        + habitacion.getNumero() + " en el hotel " + nombre + ".");
            }
        }

        // El Repositorio rechaza además un id repetido dentro del hotel
        habitaciones.agregar(habitacion);
    }

    /** Indica si este hotel tiene una habitación con ese id (lo usa Datos). */
    boolean tieneHabitacion(int idHabitacion) {
        return habitaciones.existe(idHabitacion);
    }

    /**
     * Devuelve la habitación de este hotel con ese id, o lanza una excepción
     * si no es de este hotel. Visibilidad de paquete: la usa Datos.
     */
    Habitacion buscarHabitacion(int idHabitacion) throws ElementoNoEncontradoException {
        if (!habitaciones.existe(idHabitacion)) {
            throw new ElementoNoEncontradoException("La habitación con ID " + idHabitacion
                    + " no pertenece al hotel " + nombre + ".");
        }
        return habitaciones.buscarPorId(idHabitacion);
    }

    public List<Habitacion> getHabitacionesDisponibles(
            LocalDate entrada, LocalDate salida) throws DatosInvalidosException {

        validarFechas(entrada, salida);

        List<Habitacion> disponibles = new ArrayList<>();

        for (Habitacion habitacion : habitaciones.listar()) {
            if (habitacion.estaDisponible(entrada, salida)) {
                disponibles.add(habitacion);
            }
        }

        return disponibles;
    }

    public int contarHabitacionesDisponibles(
            LocalDate entrada, LocalDate salida) throws DatosInvalidosException {

        return getHabitacionesDisponibles(entrada, salida).size();
    }

    private void validarFechas(LocalDate entrada, LocalDate salida) throws DatosInvalidosException {
        if (entrada == null || salida == null || !salida.isAfter(entrada)) {
            throw new DatosInvalidosException("Las fechas no son válidas.");
        }
    }

    @Override
    public int getId() {
        return id;
    }

    public String getNombre() {
        return nombre;
    }

    public String getCiudad() {
        return ciudad;
    }

    /** Habitaciones del hotel en orden de alta (lista no modificable). */
    public List<Habitacion> getHabitaciones() {
        return habitaciones.listar();
    }

    public void setNombre(String nombre) throws DatosInvalidosException {
        if (nombre == null || nombre.isBlank()) {
            throw new DatosInvalidosException("El nombre del hotel es obligatorio.");
        }
        this.nombre = nombre;
    }

    public void setCiudad(String ciudad) throws DatosInvalidosException {
        if (ciudad == null || ciudad.isBlank()) {
            throw new DatosInvalidosException("La ciudad es obligatoria.");
        }
        this.ciudad = ciudad;
    }

    /** Texto legible para mostrar el hotel en la consola. */
    @Override
    public String toString() {
        return String.format("[%d] %s (%s) · %d habitación(es)",
                id, nombre, ciudad, habitaciones.contar());
    }
}
