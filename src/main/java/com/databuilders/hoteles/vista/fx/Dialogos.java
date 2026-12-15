package com.databuilders.hoteles.vista.fx;

import com.databuilders.hoteles.excepciones.GestionHotelesException;
import javafx.scene.control.Alert;
import javafx.scene.control.ButtonType;

/**
 * Ventanas de aviso comunes a todas las pantallas: el equivalente gráfico de
 * Consola.mostrarError y de las confirmaciones (s/n) de la vista de consola.
 * Así todas las pantallas muestran los errores del mismo modo.
 *
 * Creada con ayuda de IA (Claude) en el Producto 5.
 */
public final class Dialogos {

    private Dialogos() {
    }

    /** Muestra el mensaje de un error del proyecto (datos inválidos, no encontrado...). */
    public static void mostrarError(GestionHotelesException e) {
        mostrarError(e.getMessage());
    }

    public static void mostrarError(String mensaje) {
        mostrar(Alert.AlertType.ERROR, "Error", mensaje);
    }

    public static void informar(String mensaje) {
        mostrar(Alert.AlertType.INFORMATION, "Información", mensaje);
    }

    /**
     * Pide confirmación antes de una operación que no se puede deshacer
     * (eliminar un cliente, cancelar una reserva).
     *
     * @return true si el usuario pulsa Aceptar
     */
    public static boolean confirmar(String pregunta) {
        Alert alerta = crear(Alert.AlertType.CONFIRMATION, "Confirmar", pregunta);
        return alerta.showAndWait().filter(boton -> boton == ButtonType.OK).isPresent();
    }

    private static void mostrar(Alert.AlertType tipo, String titulo, String mensaje) {
        crear(tipo, titulo, mensaje).showAndWait();
    }

    private static Alert crear(Alert.AlertType tipo, String titulo, String mensaje) {
        Alert alerta = new Alert(tipo);
        alerta.setTitle(titulo);
        alerta.setHeaderText(null);
        alerta.setContentText(mensaje);
        return alerta;
    }
}
