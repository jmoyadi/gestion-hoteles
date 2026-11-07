package com.databuilders.hoteles.vista;

import com.databuilders.hoteles.excepciones.GestionHotelesException;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.time.format.ResolverStyle;
import java.util.List;
import java.util.Scanner;

/**
 * Lectura del teclado y escritura en pantalla comunes a todas las vistas.
 *
 * Antes cada vista tenía su propia copia de estos métodos; se reúnen aquí
 * para que un cambio (por ejemplo, el formato de fecha) se haga una sola vez.
 * Hay una única instancia, creada en Main con el único Scanner del programa,
 * que se pasa a todas las vistas.
 *
 * Clase común extraída con ayuda de IA (Claude) en el Producto 3.
 */
public class Consola {

    /** Formato dd/mm/aaaa; STRICT rechaza fechas imposibles como el 31/02. */
    private static final DateTimeFormatter FORMATO_FECHA =
            DateTimeFormatter.ofPattern("dd/MM/uuuu")
                    .withResolverStyle(ResolverStyle.STRICT);

    private final Scanner teclado;

    public Consola(Scanner teclado) {
        if (teclado == null) {
            throw new IllegalArgumentException("El teclado no puede ser nulo.");
        }
        this.teclado = teclado;
    }

    /** Lee una línea sin espacios al principio ni al final. */
    public String leerTexto(String mensaje) {
        System.out.print(mensaje);
        return teclado.nextLine().trim();
    }

    /** Pide un número entero hasta que se escriba uno válido. */
    public int leerEntero(String mensaje) {
        while (true) {
            try {
                return Integer.parseInt(leerTexto(mensaje));
            } catch (NumberFormatException e) {
                System.out.println("Debes introducir un número entero.");
            }
        }
    }

    /** Pide un número decimal; admite coma o punto (85,50 o 85.50). */
    public double leerDecimal(String mensaje) {
        while (true) {
            try {
                return Double.parseDouble(leerTexto(mensaje).replace(',', '.'));
            } catch (NumberFormatException e) {
                System.out.println("Debes introducir un número (por ejemplo 85,50).");
            }
        }
    }

    /** Pide una respuesta s/n; acepta s, si, sí, n y no. */
    public boolean leerSiNo(String mensaje) {
        while (true) {
            String respuesta = leerTexto(mensaje).toLowerCase();
            if (respuesta.equals("s") || respuesta.equals("si")
                    || respuesta.equals("sí")) {
                return true;
            }
            if (respuesta.equals("n") || respuesta.equals("no")) {
                return false;
            }
            System.out.println("Responde s o n.");
        }
    }

    /** Pide una fecha en formato dd/mm/aaaa hasta que sea válida. */
    public LocalDate leerFecha(String mensaje) {
        while (true) {
            try {
                return LocalDate.parse(leerTexto(mensaje), FORMATO_FECHA);
            } catch (DateTimeParseException e) {
                System.out.println("Fecha no válida. Usa el formato dd/mm/aaaa.");
            }
        }
    }

    /** Escribe una fecha en el mismo formato dd/mm/aaaa con el que se pide. */
    public String formatearFecha(LocalDate fecha) {
        return fecha.format(FORMATO_FECHA);
    }

    /**
     * Pide la categoría de habitación con un menú numerado. Devuelve texto
     * porque las vistas no conocen las clases del modelo; el controlador la
     * traduce a Estandar, Superior o Suite.
     */
    public String leerCategoria() {
        while (true) {
            System.out.println("Categoría: 1. Estándar  2. Superior  3. Suite");
            switch (leerEntero("Elige la categoría: ")) {
                case 1 -> {
                    return "estandar";
                }
                case 2 -> {
                    return "superior";
                }
                case 3 -> {
                    return "suite";
                }
                default -> System.out.println("Categoría no válida.");
            }
        }
    }

    /** Muestra una lista con título, o «(no hay resultados)» si está vacía. */
    public void mostrarLista(String titulo, List<String> elementos) {
        System.out.println("\n" + titulo + ":");
        if (elementos.isEmpty()) {
            System.out.println("  (no hay resultados)");
        } else {
            for (String elemento : elementos) {
                System.out.println("  " + elemento);
            }
        }
    }

    /** Muestra el mensaje de un error de la aplicación. */
    public void mostrarError(GestionHotelesException e) {
        System.out.println("Error: " + e.getMessage());
    }
}
