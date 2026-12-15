package com.databuilders.hoteles.vista.fx;

import com.databuilders.hoteles.controlador.MenuController;
import com.databuilders.hoteles.excepciones.GestionHotelesException;
import com.databuilders.hoteles.modelo.Datos;
import com.databuilders.hoteles.modelo.dao.DAOFactory;
import javafx.application.Application;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.stage.Stage;

import java.io.IOException;
import java.lang.reflect.InvocationTargetException;

/**
 * Aplicación JavaFX (Producto 5): sustituye a la vista de consola.
 *
 * Hace lo mismo que hacía Main con la consola, pero con el ciclo de vida de
 * JavaFX:
 * - start(): crea la fábrica de DAO (JPA), Datos y MenuController, finaliza
 *   las reservas pasadas y abre la ventana principal desde su FXML;
 * - stop(): JavaFX lo llama al cerrar la última ventana; cierra la
 *   persistencia (fabrica.cerrar()), como el finally del Main de consola.
 *
 * El modelo y los controladores son los mismos que con la consola: solo
 * cambia la capa de la vista.
 *
 * Creada con ayuda de IA (Claude) en el Producto 5.
 */
public class AplicacionHoteles extends Application {

    private DAOFactory fabrica;
    private MenuController controlador;

    @Override
    public void start(Stage ventana) throws IOException {
        // Igual que en el P4: para volver a JDBC basta con cambiar Tipo.JPA
        fabrica = DAOFactory.getDAOFactory(DAOFactory.Tipo.JPA);
        controlador = new MenuController(new Datos(fabrica));

        // Antes de abrir la ventana, como hacía MenuView en la consola. Es la
        // primera operación con la base de datos, así que aquí arranca JPA.
        finalizarReservasPasadas();

        FXMLLoader cargador = new FXMLLoader(
                AplicacionHoteles.class.getResource("ventana_principal.fxml"));
        // El FXML crea sus clases de vista con esta fábrica, que les pasa el
        // MenuController. Los fx:include de cada pestaña usan la misma.
        cargador.setControllerFactory(this::crearVista);
        Parent raiz = cargador.load();

        ventana.setTitle("Gestor de hoteles · DataBuilders");
        ventana.setScene(new Scene(raiz, 1000, 650));
        ventana.setMinWidth(800);
        ventana.setMinHeight(500);
        ventana.show();
    }

    /** Pasa a FINALIZADA las reservas cuya salida ya ha pasado y avisa si hay alguna. */
    private void finalizarReservasPasadas() {
        try {
            int finalizadas = controlador.finalizarReservasPasadas();
            if (finalizadas > 0) {
                Dialogos.informar("Se han marcado como finalizadas " + finalizadas
                        + " reserva(s) cuya fecha de salida ya ha pasado.");
            }
        } catch (GestionHotelesException e) {
            // Por ejemplo, MySQL parado: se avisa y la ventana se abre igualmente
            Dialogos.mostrarError(e);
        }
    }

    /**
     * Crea la clase de vista que indica el fx:controller de cada FXML.
     * Todas las clases de vista tienen un constructor que recibe el
     * MenuController: así cada pantalla pide el controlador que necesita y no
     * hay que tocar este método al añadir una pantalla nueva.
     */
    private Object crearVista(Class<?> tipo) {
        try {
            return tipo.getConstructor(MenuController.class).newInstance(controlador);
        } catch (NoSuchMethodException | InstantiationException | IllegalAccessException
                 | InvocationTargetException e) {
            throw new IllegalStateException("No se ha podido crear la vista "
                    + tipo.getSimpleName() + ": necesita un constructor público que reciba un MenuController.", e);
        }
    }

    @Override
    public void stop() {
        if (fabrica != null) {
            fabrica.cerrar();
        }
    }
}
