package com.databuilders.hoteles.modelo;

import com.databuilders.hoteles.excepciones.DatosInvalidosException;
import jakarta.persistence.Column;
import jakarta.persistence.DiscriminatorValue;
import jakarta.persistence.Entity;
import jakarta.persistence.PrimaryKeyJoinColumn;
import jakarta.persistence.Table;

/**
 * Representa una habitación suite.
 *
 * HEREDA de la clase Habitacion los atributos comunes
 * a todos los tipos de habitación.
 *
 * Producto 4: entidad JPA. Sus atributos propios están en la tabla habitacion_suite,
 * cuya clave (habitacion_id) es también clave foránea a habitacion.id.
 * Mapeo JPA añadido con ayuda de IA (Claude) en el Producto 4.
 */
@Entity
@Table(name = "habitacion_suite")
@PrimaryKeyJoinColumn(name = "habitacion_id")
@DiscriminatorValue("SUITE")   // valor de la columna tipo para esta subclase
public class Suite extends Habitacion {

    // Atributos propios de una habitación suite
    @Column(name = "tiene_salon_independiente", nullable = false)
    private boolean tieneSalonIndependiente;
    @Column(name = "numero_banos", nullable = false)
    private int numeroBanos;

    /** Constructor sin argumentos que exige JPA. protected: solo para JPA. */
    protected Suite() {
    }

    /** Suite nueva, sin id (ver Habitacion). */
    public Suite(int numero, int capacidad, double precioNoche,
                 boolean tieneSalonIndependiente, int numeroBanos)
            throws DatosInvalidosException {
        super(numero, capacidad, precioNoche);
        comprobarBanos(numeroBanos);
        this.tieneSalonIndependiente = tieneSalonIndependiente;
        this.numeroBanos = numeroBanos;
    }

    /** Suite que ya existe, con su id. */
    public Suite(int id, int numero, int capacidad, double precioNoche,
                 boolean tieneSalonIndependiente, int numeroBanos)
            throws DatosInvalidosException {
        super(id, numero, capacidad, precioNoche);
        comprobarBanos(numeroBanos);
        this.tieneSalonIndependiente = tieneSalonIndependiente;
        this.numeroBanos = numeroBanos;
    }

    /** Regla común a los dos constructores. */
    private static void comprobarBanos(int numeroBanos) throws DatosInvalidosException {
        if (numeroBanos <= 0) {
            throw new DatosInvalidosException("El número de baños debe ser positivo.");
        }
    }

    public boolean isTieneSalonIndependiente() {
        return tieneSalonIndependiente;
    }

    public void setTieneSalonIndependiente(boolean tieneSalonIndependiente) {
        this.tieneSalonIndependiente = tieneSalonIndependiente;
    }

    public int getNumeroBanos() {
        return numeroBanos;
    }

    public void setNumeroBanos(int numeroBanos) throws DatosInvalidosException {
        if (numeroBanos <= 0) {
            throw new DatosInvalidosException("El número de baños debe ser positivo.");
        }
        this.numeroBanos = numeroBanos;
    }

    @Override
    public String toString() {
        return "Suite · " + super.toString()
                + " · salón independiente: " + siNo(tieneSalonIndependiente)
                + " · baños: " + numeroBanos;
    }
}
