package com.databuilders.hoteles.modelo.dao;

import com.databuilders.hoteles.modelo.dao.jdbc.JdbcDAOFactory;

/**
 * Fábrica de DAO (patrón Factory, en su variante Abstract Factory).
 *
 * Datos no crea los DAO con new ClienteDAOJdbc()...: se los pide a una
 * fábrica. Así Datos solo conoce las interfaces (ClienteDAO, HotelDAO...) y
 * no sabe qué tecnología hay detrás.
 *
 * Es abstracta: cada tecnología de persistencia tiene su propia fábrica
 * concreta que crea sus DAO. Ahora solo existe JdbcDAOFactory; en el
 * Producto 4 se añadirá otra (JPA) y un valor nuevo en Tipo, sin cambiar
 * Datos ni las interfaces.
 *
 * Creada con ayuda de IA (Claude) en el Producto 3.
 */
public abstract class DAOFactory {

    /** Tecnologías de persistencia disponibles. */
    public enum Tipo {
        /** MySQL con JDBC (Producto 3). */
        JDBC
    }

    /**
     * Devuelve la fábrica de la tecnología indicada.
     *
     * @param tipo tecnología de persistencia
     * @return la fábrica concreta, que crea los DAO de esa tecnología
     */
    public static DAOFactory getDAOFactory(Tipo tipo) {
        if (tipo == null) {
            throw new IllegalArgumentException("El tipo de persistencia no puede ser nulo.");
        }
        return switch (tipo) {
            case JDBC -> new JdbcDAOFactory();
        };
    }

    public abstract ClienteDAO getClienteDAO();

    public abstract HotelDAO getHotelDAO();

    public abstract HabitacionDAO getHabitacionDAO();

    public abstract ReservaDAO getReservaDAO();
}
