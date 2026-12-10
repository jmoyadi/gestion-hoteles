package com.databuilders.hoteles.vista.fx;

import com.databuilders.hoteles.controlador.MenuController;

/**
 * Clase de vista de hoteles.fxml (pestaña Hoteles).
 *
 * Esqueleto de la fase 1: la pantalla se completa en la fase 2. Recibe el
 * MenuController y toma de él los controladores que necesite.
 *
 * Creada con ayuda de IA (Claude) en el Producto 5.
 */
public class HotelesVista {

    private final MenuController controlador;

    public HotelesVista(MenuController controlador) {
        this.controlador = controlador;
    }

    MenuController getControlador() {
        return controlador;
    }
}
