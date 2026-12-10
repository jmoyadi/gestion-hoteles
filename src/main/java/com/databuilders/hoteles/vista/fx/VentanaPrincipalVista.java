package com.databuilders.hoteles.vista.fx;

import com.databuilders.hoteles.controlador.MenuController;
import javafx.application.Platform;
import javafx.fxml.FXML;

/**
 * Clase de vista de ventana_principal.fxml: el menú superior y las pestañas
 * de cada sección (el equivalente a MenuView en la consola).
 *
 * JavaFX llama «controlador» (fx:controller) a esta clase, pero pertenece a la
 * capa de la vista: solo atiende los eventos de la ventana. Por eso se llama
 * …Vista, para no confundirla con los controladores del proyecto.
 *
 * Creada con ayuda de IA (Claude) en el Producto 5.
 */
public class VentanaPrincipalVista {

    private final MenuController controlador;

    public VentanaPrincipalVista(MenuController controlador) {
        this.controlador = controlador;
    }

    /** Menú Archivo › Salir: cierra la aplicación (JavaFX llamará a stop()). */
    @FXML
    private void salir() {
        Platform.exit();
    }

    /** Menú Ayuda › Acerca de. */
    @FXML
    private void acercaDe() {
        Dialogos.informar("Gestor de hoteles · Grupo DataBuilders\n"
                + "FP.447 · Producto 5: interfaz gráfica con JavaFX.\n"
                + "Persistencia con JPA (Hibernate) y MySQL.");
    }

    MenuController getControlador() {
        return controlador;
    }
}
