package com.databuilders.hoteles.modelo.dao.jdbc;

import com.databuilders.hoteles.modelo.dao.ClienteDAO;
import com.databuilders.hoteles.modelo.dao.DAOFactory;
import com.databuilders.hoteles.modelo.dao.HabitacionDAO;
import com.databuilders.hoteles.modelo.dao.HotelDAO;
import com.databuilders.hoteles.modelo.dao.ReservaDAO;

/**
 * Fábrica concreta de los DAO JDBC (MySQL).
 *
 * Los DAO JDBC no guardan estado (cada método abre y cierra su conexión),
 * así que se crea uno de cada al construir la fábrica y se devuelve siempre
 * el mismo, en lugar de crear uno nuevo en cada llamada.
 *
 * Los tipos de retorno son las interfaces: quien usa la fábrica no ve las
 * clases JDBC.
 *
 * Creada con ayuda de IA (Claude) en el Producto 3.
 */
public class JdbcDAOFactory extends DAOFactory {

    private final ClienteDAO clienteDAO = new ClienteDAOJdbc();
    private final HotelDAO hotelDAO = new HotelDAOJdbc();
    private final HabitacionDAO habitacionDAO = new HabitacionDAOJdbc();
    private final ReservaDAO reservaDAO = new ReservaDAOJdbc();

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
}
