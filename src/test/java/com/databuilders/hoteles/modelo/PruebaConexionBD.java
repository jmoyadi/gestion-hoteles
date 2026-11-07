package com.databuilders.hoteles.modelo;

import com.databuilders.hoteles.modelo.dao.ConexionBD;

import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;

/**
 * Comprobación manual de la conexión con MySQL: se ejecuta con el botón de
 * play de IntelliJ (tiene un main).
 *
 * No es una prueba JUnit a propósito: necesita un MySQL en marcha con la base
 * de datos creada y un db.properties propio, así que como prueba automática
 * haría fallar "mvn test" en cualquier equipo que no los tenga.
 *
 * Además de conectar, muestra la versión del servidor y avisa si es anterior
 * a la 8.0, que es la mínima que necesita gestor_hotel.sql.
 *
 * Comprobación de la versión añadida con ayuda de IA (Claude) en el Producto 3.
 */
public class PruebaConexionBD {

    public static void main(String[] args) {
        try (Connection conexion = ConexionBD.obtenerConexion();
             Statement consulta = conexion.createStatement();
             ResultSet resultado = consulta.executeQuery("SELECT VERSION(), DATABASE()")) {

            resultado.next();
            String version = resultado.getString(1);
            String baseDatos = resultado.getString(2);

            System.out.println("Conexión con MySQL establecida correctamente.");
            System.out.println("Versión del servidor: " + version);
            System.out.println("Base de datos: " + baseDatos);

            // La versión empieza por el número principal: "8.0.44", "9.5.0"...
            int principal = Integer.parseInt(version.split("\\.")[0]);
            if (principal < 8) {
                System.out.println("AVISO: gestor_hotel.sql necesita MySQL 8.0 o posterior.");
            }

        } catch (SQLException e) {
            System.out.println("Error al conectar con MySQL: " + e.getMessage());
        }
    }
}
