package com.databuilders.hoteles;

import com.databuilders.hoteles.modelo.Datos;
import com.databuilders.hoteles.modelo.dao.DAOFactory;
import com.databuilders.hoteles.controlador.MenuController;
import com.databuilders.hoteles.vista.Consola;
import com.databuilders.hoteles.vista.MenuView;

import java.util.Scanner;

/**
 * Versión de consola de la aplicación (productos 2 a 4). Desde el Producto 5
 * el programa se abre con la interfaz gráfica (Main); esta clase se conserva
 * para comparar resultados y como muestra del MVC: el mismo modelo y los
 * mismos controladores funcionan con dos vistas distintas.
 * Renombrada con ayuda de IA (Claude) en el Producto 5.
 */
public class MainConsola {

    public static void main(String[] args) {
        // Datos guarda la información en MySQL con los DAO que crea la fábrica.
        // Producto 4: se usa JPA (Hibernate). Para volver a JDBC basta con
        // cambiar Tipo.JPA por Tipo.JDBC en esta línea.
        DAOFactory fabrica = DAOFactory.getDAOFactory(DAOFactory.Tipo.JPA);
        Datos datos = new Datos(fabrica);

        MenuController controlador = new MenuController(datos);

        // Un único Scanner para todo el programa, dentro de la Consola común
        // que comparten todas las vistas.
        Consola consola = new Consola(new Scanner(System.in));
        MenuView vista = new MenuView(controlador, consola);

        try {
            vista.mostrarMenu();
        } finally {
            // Al salir (o si algo falla) se liberan los recursos de la
            // persistencia: con JPA, la EntityManagerFactory y sus conexiones
            fabrica.cerrar();
        }
    }
}
