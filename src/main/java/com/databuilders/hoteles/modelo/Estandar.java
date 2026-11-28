package com.databuilders.hoteles.modelo;

import com.databuilders.hoteles.excepciones.DatosInvalidosException;
import jakarta.persistence.Column;
import jakarta.persistence.DiscriminatorValue;
import jakarta.persistence.Entity;
import jakarta.persistence.PrimaryKeyJoinColumn;
import jakarta.persistence.Table;

/**
 * Representa una habitación estándar.
 *
 * HEREDA de la clase Habitacion los atributos comunes
 * a todos los tipos de habitación.
 *
 * Producto 4: entidad JPA. Sus atributos propios están en la tabla habitacion_estandar,
 * cuya clave (habitacion_id) es también clave foránea a habitacion.id.
 * Mapeo JPA añadido con ayuda de IA (Claude) en el Producto 4.
 */
@Entity
@Table(name = "habitacion_estandar")
@PrimaryKeyJoinColumn(name = "habitacion_id")
@DiscriminatorValue("ESTANDAR")   // valor de la columna tipo para esta subclase
public class Estandar extends Habitacion {

    // Atributos propios de una habitación estándar
    @Column(name = "tiene_escritorio", nullable = false)
    private boolean tieneEscritorio;
    @Column(name = "tiene_minibar", nullable = false)
    private boolean tieneMinibar;

    /** Constructor sin argumentos que exige JPA. protected: solo para JPA. */
    protected Estandar() {
    }

    /** Habitación estándar nueva, sin id (ver Habitacion). */
    public Estandar(int numero, int capacidad, double precioNoche,
                    boolean tieneEscritorio, boolean tieneMinibar)
            throws DatosInvalidosException {
        super(numero, capacidad, precioNoche);
        this.tieneEscritorio = tieneEscritorio;
        this.tieneMinibar = tieneMinibar;
    }

    /** Habitación estándar que ya existe, con su id. */
    public Estandar(int id, int numero, int capacidad, double precioNoche,
                    boolean tieneEscritorio, boolean tieneMinibar)
            throws DatosInvalidosException {
        super(id, numero, capacidad, precioNoche);
        this.tieneEscritorio = tieneEscritorio;
        this.tieneMinibar = tieneMinibar;
    }

    public boolean isTieneEscritorio() {
        return tieneEscritorio;
    }

    public void setTieneEscritorio(boolean tieneEscritorio) {
        this.tieneEscritorio = tieneEscritorio;
    }

    public boolean isTieneMinibar() {
        return tieneMinibar;
    }

    public void setTieneMinibar(boolean tieneMinibar) {
        this.tieneMinibar = tieneMinibar;
    }

    @Override
    public String toString() {
        return "Estándar · " + super.toString()
                + " · escritorio: " + siNo(tieneEscritorio)
                + " · minibar: " + siNo(tieneMinibar);
    }
}
