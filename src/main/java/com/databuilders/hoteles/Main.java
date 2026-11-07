package com.databuilders.hoteles;

import com.databuilders.hoteles.modelo.Datos;
import com.databuilders.hoteles.controlador.MenuController;
import com.databuilders.hoteles.vista.Consola;
import com.databuilders.hoteles.vista.MenuView;

import java.util.Scanner;

public class Main {

    public static void main(String[] args) {
        Datos datos = new Datos();

        MenuController controlador = new MenuController(datos);

        // Un único Scanner para todo el programa, dentro de la Consola común
        // que comparten todas las vistas.
        Consola consola = new Consola(new Scanner(System.in));
        MenuView vista = new MenuView(controlador, consola);

        vista.mostrarMenu();
    }
}
