package com.databuilders.hoteles.modelo;

import com.databuilders.hoteles.excepciones.DatosInvalidosException;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.Transient;

import java.util.ArrayList;
import java.util.List;

/**
 * Representa un cliente de la cadena hotelera.
 *
 * Contiene los datos básicos necesarios para identificar a cada cliente.
 *
 * Atributos de relación añadidos con ayuda de IA (Claude).
 *
 * Producto 4: es una entidad JPA que se guarda en la tabla cliente. Las
 * anotaciones van en los atributos, así que JPA los lee y escribe
 * directamente, sin pasar por los setters, que validan los datos.
 * Mapeo JPA añadido con ayuda de IA (Claude) en el Producto 4.
 */
@Entity
@Table(name = "cliente")
public class Cliente implements Identificable {

    // Atributos privados de Cliente
    // El id lo genera MySQL (AUTO_INCREMENT): IDENTITY le dice a JPA que lo
    // lea de la base de datos después del INSERT.
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private int id;

    @Column(name = "nombre", nullable = false, length = 100)
    private String nombre;

    @Column(name = "apellidos", nullable = false, length = 150)
    private String apellidos;

    @Column(name = "email", nullable = false, length = 150, unique = true)
    private String email;

    // Relaciones (líneas del diagrama de clases)
    // Cliente 1 —realiza— 0..* Reserva: reservas hechas por este cliente
    // @Transient: no es una columna de la tabla cliente; Datos carga las
    // reservas aparte, como en el Producto 3.
    @Transient
    private List<Reserva> reservas = new ArrayList<>();

    /**
     * Constructor sin argumentos que exige JPA para crear el objeto al leer
     * una fila. protected: el resto de la aplicación debe usar los
     * constructores que validan los datos.
     */
    protected Cliente() {
    }

    /**
     * Crea un cliente nuevo, todavía sin guardar: el id es 0 hasta que se guarda
     * en la base de datos, que lo genera (AUTO_INCREMENT), y Datos lo asigna
     * con asignarId(). Es el constructor de las altas.
     *
     * Constructor sin id añadido con ayuda de IA (Claude) en el Producto 3.
     */
    public Cliente(String nombre, String apellidos, String email)
            throws DatosInvalidosException {
        if (nombre == null || nombre.isBlank()) {
            throw new DatosInvalidosException("El nombre es obligatorio.");
        }
        if (apellidos == null || apellidos.isBlank()) {
            throw new DatosInvalidosException("Los apellidos son obligatorios.");
        }
        if (email == null || !email.matches("^[^\\s@]+@[^\\s@]+\\.[^\\s@]+$")) {
            throw new DatosInvalidosException("El email no es válido.");
        }

        this.nombre = nombre;
        this.apellidos = apellidos;
        this.email = email;
    }

    /**
     * Crea un cliente que ya existe, con su id (por ejemplo, al leerlo de la base
     * de datos). Valida lo mismo que el constructor sin id y además el id.
     */
    public Cliente(int id, String nombre, String apellidos, String email)
            throws DatosInvalidosException {
        this(nombre, apellidos, email);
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
     * Registra una reserva hecha por este cliente.
     * Visibilidad de paquete: solo la llama Datos, al cargar las reservas del
     * cliente leídas de la base de datos (así se muestran y se cuentan).
     */
    void agregarReserva(Reserva reserva) {
        if (reserva == null) {
            throw new IllegalArgumentException("La reserva no puede ser nula.");
        }
        if (!reservas.contains(reserva)) {
            reservas.add(reserva);
        }
    }

    @Override
    public int getId() {
        return id;
    }

    public String getNombre() {
        return nombre;
    }

    public String getApellidos() {
        return apellidos;
    }

    public String getEmail() {
        return email;
    }

    public List<Reserva> getReservas() {
        return new ArrayList<>(reservas);
    }

    public void setNombre(String nombre) throws DatosInvalidosException {
        if (nombre == null || nombre.isBlank()) {
            throw new DatosInvalidosException("El nombre es obligatorio.");
        }
        this.nombre = nombre;
    }

    public void setApellidos(String apellidos) throws DatosInvalidosException {
        if (apellidos == null || apellidos.isBlank()) {
            throw new DatosInvalidosException("Los apellidos son obligatorios.");
        }
        this.apellidos = apellidos;
    }

    public void setEmail(String email) throws DatosInvalidosException {
        if (email == null || !email.matches("^[^\\s@]+@[^\\s@]+\\.[^\\s@]+$")) {
            throw new DatosInvalidosException("El email no es válido.");
        }
        this.email = email;
    }

    /** Texto legible para mostrar el cliente en la consola. */
    @Override
    public String toString() {
        return String.format("[%d] %s %s · %s · %d reserva(s)",
                id, nombre, apellidos, email, reservas.size());
    }
}
