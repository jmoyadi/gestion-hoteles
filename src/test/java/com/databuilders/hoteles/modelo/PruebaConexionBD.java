package com.databuilders.hoteles.modelo;
import com.databuilders.hoteles.ConexionBD;

import java.sql.Connection;
import java.sql.SQLException;

public class PruebaConexionBD {

    public static void main(String[] args) {

        try (Connection conexion = ConexionBD.obtenerConexion()) {

            if (conexion != null) {
                System.out.println("¡Conexión con MySQL establecida correctamente!");
            }

        } catch (SQLException e) {
            System.out.println("Error al conectar con MySQL:");
            e.printStackTrace();
        }
    }
}