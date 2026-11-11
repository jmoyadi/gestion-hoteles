package com.databuilders.hoteles.excepciones;

/**
 * Error de la base de datos que no corresponde a ninguna regla de la
 * aplicación: MySQL parado, usuario o contraseña incorrectos, falta
 * db.properties, una tabla que no existe...
 *
 * Los errores que sí son reglas de la aplicación (un email repetido, una
 * habitación ocupada...) se traducen a su excepción propia. Esta recoge el
 * resto, para que la vista muestre un mensaje en lugar de que el programa
 * termine con una SQLException.
 *
 * Guarda la SQLException original como causa (getCause()) para depurar.
 *
 * Creada con ayuda de IA (Claude) en el Producto 3.
 */
public class PersistenciaException extends GestionHotelesException {

    private static final long serialVersionUID = 1L;

    public PersistenciaException(String mensaje, Throwable causa) {
        super(mensaje, causa);
    }
}
