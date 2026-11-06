package com.databuilders.hoteles;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.io.FileInputStream;
import java.io.IOException;
import java.util.Properties;

public class ConexionBD {

    private static final String ARCHIVO_CONFIGURACION = "db.properties";

    public static Connection obtenerConexion() throws SQLException {

        Properties propiedades = new Properties();

        try (FileInputStream archivo = new FileInputStream(ARCHIVO_CONFIGURACION)) {
            propiedades.load(archivo);

        } catch (IOException e) {
            throw new SQLException("No se ha podido cargar la configuración de la base de datos.", e);
        }

        String url = propiedades.getProperty("db.url");
        String usuario = propiedades.getProperty("db.username");
        String password = propiedades.getProperty("db.password");

        return DriverManager.getConnection(url, usuario, password);
    }
}