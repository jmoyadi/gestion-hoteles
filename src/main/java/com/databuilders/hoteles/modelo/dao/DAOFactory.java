package com.databuilders.hoteles.modelo.dao;

import com.databuilders.hoteles.modelo.dao.jdbc.JdbcDAOFactory;
import com.databuilders.hoteles.modelo.dao.jpa.JpaDAOFactory;

/**
 * Fábrica de DAO (patrón Factory, en su variante Abstract Factory).
 *
 * Datos no crea los DAO con new ClienteDAOJdbc()...: se los pide a una
 * fábrica. Así Datos solo conoce las interfaces (ClienteDAO, HotelDAO...) y
 * no sabe qué tecnología hay detrás.
 *
 * Es abstracta: cada tecnología de persistencia tiene su propia fábrica
 * concreta que crea sus DAO: JdbcDAOFactory (Producto 3) y JpaDAOFactory
 * (Producto 4). Añadir JPA ha consistido en una fábrica nueva y un valor
 * nuevo en Tipo, sin cambiar Datos, los controladores, las vistas ni las
 * interfaces DAO.
 *
 * Creada con ayuda de IA (Claude) en el Producto 3. Tipo.JPA y cerrar()
 * añadidos con ayuda de IA (Claude) en el Producto 4.
 */
public abstract class DAOFactory {

    /** Tecnologías de persistencia disponibles. */
    public enum Tipo {
        /** MySQL con JDBC (Producto 3). */
        JDBC,
        /** MySQL con JPA, mapeo objeto-relacional con Hibernate (Producto 4). */
        JPA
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
            case JPA -> new JpaDAOFactory();
        };
    }

    public abstract ClienteDAO getClienteDAO();

    public abstract HotelDAO getHotelDAO();

    public abstract HabitacionDAO getHabitacionDAO();

    public abstract ReservaDAO getReservaDAO();

    /**
     * Libera los recursos de la tecnología al salir del programa. Por defecto
     * no hace nada (JDBC abre y cierra una conexión en cada operación); la
     * fábrica JPA lo sobrescribe para cerrar la EntityManagerFactory.
     * Así Main cierra la persistencia sin saber qué tecnología se usa.
     */
    public void cerrar() {
    }
}
