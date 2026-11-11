package com.databuilders.hoteles.modelo;

import com.databuilders.hoteles.excepciones.DatosInvalidosException;

/**
 * Representa una habitación superior.
 *
 * HEREDA de la clase Habitacion los atributos comunes
 * a todos los tipos de habitación.
 */
public class Superior extends Habitacion {

    // Atributos propios de una habitación superior
    private boolean tieneZonaEstar;
    private boolean tieneVistas;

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
