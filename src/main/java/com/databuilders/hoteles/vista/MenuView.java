
package com.databuilders.hoteles.vista;

import com.databuilders.hoteles.controlador.MenuController;

/**
 * Vista principal de la aplicación Gestor Hotel.
 * Permite acceder a los diferentes módulos del sistema.
 */
public class MenuView {

    private final ClienteView clienteView;
    private final HotelView hotelView;
    private final HabitacionView habitacionView;
    private final ReservaView reservaView;
    private final Consola consola;

    public MenuView(MenuController controlador, Consola consola) {
        this.consola = consola;

        this.clienteView = new ClienteView(
                controlador.getClienteController(), consola);

        this.hotelView = new HotelView(
                controlador.getHotelController(), consola);

        this.habitacionView = new HabitacionView(
                controlador.getHabitacionController(), consola);

        this.reservaView = new ReservaView(
                controlador.getReservaController(),
                controlador.getClienteController(),
                controlador.getHabitacionController(),
                consola);
    }

    public void mostrarMenu() {
        int opcion;

        do {
            System.out.println("\n===== GESTOR HOTEL =====");
            System.out.println("1. Gestionar clientes");
            System.out.println("2. Gestionar hoteles");
            System.out.println("3. Gestionar habitaciones");
            System.out.println("4. Gestionar reservas");
            System.out.println("0. Salir");

            opcion = consola.leerEntero("Selecciona una opción: ");

            switch (opcion) {
                case 1 -> clienteView.mostrarMenu();
                case 2 -> hotelView.mostrarMenu();
                case 3 -> habitacionView.mostrarMenu();
                case 4 -> reservaView.mostrarMenu();
                case 0 -> System.out.println(
                        "Saliendo del programa...");
                default -> System.out.println(
                        "Opción no válida.");
            }

        } while (opcion != 0);
    }
}
