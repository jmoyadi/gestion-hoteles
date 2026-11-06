package com.databuilders.hoteles;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;

public class ConexionBD {

    private static final String URL = "jdbc:mysql://localhost:3306/gestor_hotel";

    public static Connection obtenerConexion() throws SQLException {
        // Pendiente de implementar la configuración de credenciales.
        return null;
    }
}