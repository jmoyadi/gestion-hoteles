package com.databuilders.hoteles;

import com.databuilders.hoteles.modelo.Datos;
import com.databuilders.hoteles.modelo.dao.DAOFactory;
import com.databuilders.hoteles.controlador.MenuController;
import com.databuilders.hoteles.vista.Consola;
import com.databuilders.hoteles.vista.MenuView;

import java.util.Scanner;

public class Main {

    public static void main(String[] args) {
        // Datos guarda la información en MySQL con los DAO que crea la fábrica
        // JDBC. Para usar otra tecnología (JPA en el Producto 4) solo cambia esta línea.
        Datos datos = new Datos(DAOFactory.getDAOFactory(DAOFactory.Tipo.JDBC));

        MenuController controlador = new MenuController(datos);

        // Un único Scanner para todo el programa, dentro de la Consola común
        // que comparten todas las vistas.
        Consola consola = new Consola(new Scanner(System.in));
        MenuView vista = new MenuView(controlador, consola);

        vista.mostrarMenu();
    }
}
