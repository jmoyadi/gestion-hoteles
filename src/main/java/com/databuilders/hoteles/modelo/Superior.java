package com.databuilders.hoteles.modelo;

import com.databuilders.hoteles.excepciones.DatosInvalidosException;
import jakarta.persistence.Column;
import jakarta.persistence.DiscriminatorValue;
import jakarta.persistence.Entity;
import jakarta.persistence.PrimaryKeyJoinColumn;
import jakarta.persistence.Table;

/**
 * Representa una habitación superior.
 *
 * HEREDA de la clase Habitacion los atributos comunes
 * a todos los tipos de habitación.
 *
 * Producto 4: entidad JPA. Sus atributos propios están en la tabla habitacion_superior,
 * cuya clave (habitacion_id) es también clave foránea a habitacion.id.
 * Mapeo JPA añadido con ayuda de IA (Claude) en el Producto 4.
 */
@Entity
@Table(name = "habitacion_superior")
@PrimaryKeyJoinColumn(name = "habitacion_id")
@DiscriminatorValue("SUPERIOR")   // valor de la columna tipo para esta subclase
public class Superior extends Habitacion {

    // Atributos propios de una habitación superior
    @Column(name = "tiene_zona_estar", nullable = false)
    private boolean tieneZonaEstar;
    @Column(name = "tiene_vistas", nullable = false)
    private boolean tieneVistas;

    /** Constructor sin argumentos que exige JPA. protected: solo para JPA. */
    protected Superior() {
    }

    /** Habitación superior nueva, sin id (ver Habitacion). */
    public Superior(int numero, int capacidad, double precioNoche,
                    boolean tieneZonaEstar, boolean tieneVistas)
            throws DatosInvalidosException {
        super(numero, capacidad, precioNoche);
        this.tieneZonaEstar = tieneZonaEstar;
        this.tieneVistas = tieneVistas;
    }

    /** Habitación superior que ya existe, con su id. */
    public Superior(int id, int numero, int capacidad, double precioNoche,
                    boolean tieneZonaEstar, boolean tieneVistas)
            throws DatosInvalidosException {
        super(id, numero, capacidad, precioNoche);
        this.tieneZonaEstar = tieneZonaEstar;
        this.tieneVistas = tieneVistas;
    }

    public boolean isTieneZonaEstar() {
        return tieneZonaEstar;
    }

    public void setTieneZonaEstar(boolean tieneZonaEstar) {
        this.tieneZonaEstar = tieneZonaEstar;
    }

    public boolean isTieneVistas() {
        return tieneVistas;
    }

    public void setTieneVistas(boolean tieneVistas) {
        this.tieneVistas = tieneVistas;
    }

    @Override
    public String toString() {
        return "Superior · " + super.toString()
                + " · zona de estar: " + siNo(tieneZonaEstar)
                + " · vistas: " + siNo(tieneVistas);
    }
}
