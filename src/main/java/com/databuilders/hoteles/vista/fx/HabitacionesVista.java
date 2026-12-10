package com.databuilders.hoteles.vista.fx;

import com.databuilders.hoteles.controlador.MenuController;

/**
 * Clase de vista de habitaciones.fxml (pestaña Habitaciones).
 *
 * Esqueleto de la fase 1: la pantalla se completa en la fase 2. Recibe el
 * MenuController y toma de él los controladores que necesite.
 *
 * Creada con ayuda de IA (Claude) en el Producto 5.
 */
public class HabitacionesVista {

    private final MenuController controlador;

    public HabitacionesVista(MenuController controlador) {
        this.controlador = controlador;
    }

    MenuController getControlador() {
        return controlador;
    }
}
