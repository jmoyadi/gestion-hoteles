package com.databuilders.hoteles.modelo.dao.jpa;

import com.databuilders.hoteles.modelo.dao.ClienteDAO;
import com.databuilders.hoteles.modelo.dao.DAOFactory;
import com.databuilders.hoteles.modelo.dao.HabitacionDAO;
import com.databuilders.hoteles.modelo.dao.HotelDAO;
import com.databuilders.hoteles.modelo.dao.ReservaDAO;

/**
 * Fábrica concreta de los DAO JPA (Hibernate sobre MySQL).
 *
 * Igual que JdbcDAOFactory: los DAO JPA no guardan estado (cada método abre
 * y cierra su EntityManager), así que se crea uno de cada al construir la
 * fábrica y se devuelve siempre el mismo. Los tipos de retorno son las
 * interfaces: Datos no ve las clases JPA.
 *
 * La EntityManagerFactory no se crea aquí: GestorJPA la crea la primera vez
 * que un DAO la necesita. Si MySQL no está disponible, el error sale en esa
 * operación y la vista lo muestra, igual que con JDBC.
 *
 * Creada con ayuda de IA (Claude) en el Producto 4.
 */
public class JpaDAOFactory extends DAOFactory {

    private final ClienteDAO clienteDAO = new ClienteDAOJpa();
    private final HotelDAO hotelDAO = new HotelDAOJpa();
    private final HabitacionDAO habitacionDAO = new HabitacionDAOJpa();
    private final ReservaDAO reservaDAO = new ReservaDAOJpa();

    @Override
    public ClienteDAO getClienteDAO() {
        return clienteDAO;
    }

    @Override
    public HotelDAO getHotelDAO() {
        return hotelDAO;
    }

    @Override
    public HabitacionDAO getHabitacionDAO() {
        return habitacionDAO;
    }

    @Override
    public ReservaDAO getReservaDAO() {
        return reservaDAO;
    }

    /** Cierra la EntityManagerFactory (y el pool de conexiones de Hibernate). */
    @Override
    public void cerrar() {
        GestorJPA.cerrar();
    }
}
