package com.databuilders.hoteles.controlador;

import com.databuilders.hoteles.modelo.Datos;

import java.util.ArrayList;
import java.util.List;

/**
 * Parte común de los controladores de cada entidad (clientes, hoteles,
 * habitaciones y reservas).
 *
 * Los cuatro trabajan con el mismo objeto Datos y devuelven a la vista
 * textos listos para mostrar. Antes cada controlador repetía el campo, la
 * comprobación del constructor y el método aTexto; ahora están solo aquí.
 * Es abstracta porque no tiene sentido crear un controlador "genérico".
 * MenuController no hereda de ella: solo reparte los controladores.
 *
 * Clase común extraída con ayuda de IA (Claude) en el Producto 3.
 */
public abstract class ControladorBase {

    /** Modelo de la aplicación; protected para que lo usen los controladores hijos. */
    protected final Datos datos;

    protected ControladorBase(Datos datos) {
        if (datos == null) {
            throw new IllegalArgumentException("Los datos no pueden ser nulos.");
        }
        this.datos = datos;
    }

    /**
     * Convierte una lista de objetos del modelo en sus textos (toString),
     * para que la vista no tenga que conocer las clases del modelo.
     */
    protected List<String> aTexto(List<?> elementos) {
        List<String> textos = new ArrayList<>();
        for (Object elemento : elementos) {
            textos.add(elemento.toString());
        }
        return textos;
    }
}
