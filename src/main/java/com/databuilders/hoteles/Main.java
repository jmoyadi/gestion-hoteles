package com.databuilders.hoteles;

import com.databuilders.hoteles.vista.fx.AplicacionHoteles;
import javafx.application.Application;

/**
 * Punto de entrada de la aplicación (Producto 5): abre la interfaz gráfica
 * JavaFX.
 *
 * Main no hereda de Application a propósito: si la clase que se ejecuta
 * hereda de Application y el proyecto no usa módulos de Java, la JVM se niega
 * a arrancar («JavaFX runtime components are missing»). Con esta clase
 * intermedia se puede ejecutar desde IntelliJ como cualquier programa.
 *
 * La versión de consola de los productos 2 a 4 sigue en MainConsola.
 * Modificada con ayuda de IA (Claude) en el Producto 5.
 */
public class Main {

    public static void main(String[] args) {
        Application.launch(AplicacionHoteles.class, args);
    }
}
