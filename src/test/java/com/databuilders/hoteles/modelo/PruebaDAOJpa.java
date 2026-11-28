package com.databuilders.hoteles.modelo;

import com.databuilders.hoteles.excepciones.GestionHotelesException;
import com.databuilders.hoteles.excepciones.PersistenciaException;
import com.databuilders.hoteles.modelo.dao.ClienteDAO;
import com.databuilders.hoteles.modelo.dao.HabitacionDAO;
import com.databuilders.hoteles.modelo.dao.HotelDAO;
import com.databuilders.hoteles.modelo.dao.jpa.ClienteDAOJpa;
import com.databuilders.hoteles.modelo.dao.jpa.GestorJPA;
import com.databuilders.hoteles.modelo.dao.jpa.HabitacionDAOJpa;
import com.databuilders.hoteles.modelo.dao.jpa.HotelDAOJpa;
import jakarta.persistence.EntityManager;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

/**
 * Comprobación manual de los DAO JPA, uno a uno, antes de usarlos en Main.
 * Se ejecuta con el botón de play de IntelliJ (tiene un main).
 *
 * Prueba cada operación y también los errores que se tienen que traducir a
 * las excepciones del proyecto. Lo que crea lo borra al final, así que la
 * base de datos queda como estaba. Conviene ejecutarlo después de
 * datos_prueba.sql (usa el cliente 1, que tiene reservas).
 *
 * No es una prueba JUnit por el mismo motivo que PruebaConexionBD: necesita
 * un MySQL en marcha y un db.properties propio.
 *
 * Creada con ayuda de IA (Claude) en el Producto 4.
 */
public class PruebaDAOJpa {

    public static void main(String[] args) {
        try {
            probarClientes();
            probarHoteles();
            probarHabitaciones();
        } finally {
            GestorJPA.cerrar();
        }
    }

    private static void probarClientes() {
        System.out.println("=== ClienteDAOJpa ===");
        ClienteDAO dao = new ClienteDAOJpa();
        int id = 0;
        try {
            // Alta: JPA pone en el objeto el id que genera MySQL
            Cliente nuevo = new Cliente("Prueba", "JPA Uno", "prueba.jpa@example.com");
            id = dao.insertar(nuevo);
            System.out.println("insertar: ID " + id + " (en el objeto: " + nuevo.getId() + ")");

            System.out.println("buscarPorId: " + dao.buscarPorId(id));

            dao.actualizar(new Cliente(id, "Prueba", "JPA Dos", "prueba.jpa@example.com"));
            System.out.println("actualizar: " + dao.buscarPorId(id).getApellidos());

            System.out.println("buscarPorNombre(\"jpa\"): " + dao.buscarPorNombre("jpa").size()
                    + " cliente(s)");
            System.out.println("listar: " + dao.listar().size() + " cliente(s)");
            System.out.println("tieneReservas(1): " + dao.tieneReservas(1)
                    + " · tieneReservas(" + id + "): " + dao.tieneReservas(id));
        } catch (GestionHotelesException e) {
            System.out.println("ERROR inesperado: " + e.getMessage());
        }

        // Errores que deben llegar como excepciones del proyecto
        esperarError("insertar email repetido", () ->
                dao.insertar(new Cliente("Otro", "Cliente", "ana.lopez@example.com")));
        esperarError("buscarPorId(9999)", () -> dao.buscarPorId(9999));
        esperarError("eliminar cliente con reservas (1)", () -> dao.eliminar(1));

        // Limpieza: se borra el cliente de prueba
        if (id > 0) {
            try {
                dao.eliminar(id);
                System.out.println("eliminar: cliente " + id + " borrado");
            } catch (GestionHotelesException e) {
                System.out.println("ERROR al borrar el cliente de prueba: " + e.getMessage());
            }
        }
    }

    private static void probarHoteles() {
        System.out.println("=== HotelDAOJpa ===");
        HotelDAO dao = new HotelDAOJpa();
        int id = 0;
        try {
            Hotel nuevo = new Hotel("Hotel Prueba JPA", "Cádiz");
            id = dao.insertar(nuevo);
            System.out.println("insertar: ID " + id + " (en el objeto: " + nuevo.getId() + ")");
            System.out.println("buscarPorId(1): " + dao.buscarPorId(1).getNombre());
            System.out.println("listar: " + dao.listar().size() + " hotel(es)");
            System.out.println("buscarPorCiudad(\"malaga\"): " + dao.buscarPorCiudad("malaga").size()
                    + " hotel(es)");
        } catch (GestionHotelesException e) {
            System.out.println("ERROR inesperado: " + e.getMessage());
        }

        esperarError("buscarPorId(9999)", () -> dao.buscarPorId(9999));

        // Limpieza: HotelDAO no tiene eliminar (la aplicación no borra hoteles),
        // así que el hotel de prueba se borra directamente con un EntityManager
        if (id > 0) {
            try (EntityManager em = GestorJPA.crearEntityManager()) {
                em.getTransaction().begin();
                em.remove(em.find(Hotel.class, id));
                em.getTransaction().commit();
                System.out.println("limpieza: hotel " + id + " borrado");
            } catch (PersistenciaException e) {
                System.out.println("ERROR al borrar el hotel de prueba: " + e.getMessage());
            }
        }
    }

    private static void probarHabitaciones() {
        System.out.println("=== HabitacionDAOJpa ===");
        HabitacionDAO dao = new HabitacionDAOJpa();
        LocalDate hoy = LocalDate.now();
        int id = 0;
        try {
            // Alta de una Suite en el hotel 1: un solo persist, dos INSERT
            Hotel hotel = new HotelDAOJpa().buscarPorId(1);
            Suite nueva = new Suite(999, 2, 300.0, true, 1);
            nueva.asignarHotel(hotel);      // lo mismo que hace Datos antes de guardar
            id = dao.insertar(1, nueva);
            System.out.println("insertar: ID " + id + " (en el objeto: " + nueva.getId() + ")");

            System.out.println("listarPorHotel(1):");
            for (Habitacion h : dao.listarPorHotel(1)) {
                System.out.println("   " + h.getClass().getSimpleName() + " · " + h);
            }
            System.out.print("buscarDisponibles(1, hoy, mañana): números");
            for (Habitacion h : dao.buscarDisponibles(1, hoy, hoy.plusDays(1))) {
                System.out.print(" " + h.getNumero());
            }
            System.out.println();

            // Comprobación que no depende del día: con las fechas de la reserva 2
            // (siempre futura en datos_prueba.sql), sus habitaciones no pueden salir libres
            comprobarOcupadas(dao, 2);

            // Número repetido en el mismo hotel
            Estandar repetida = new Estandar(999, 2, 50.0, true, false);
            repetida.asignarHotel(hotel);
            esperarError("insertar número repetido (999)", () -> dao.insertar(1, repetida));

            // Hotel que no existe
            Estandar sinHotel = new Estandar(998, 2, 50.0, true, false);
            sinHotel.asignarHotel(new Hotel(9999, "No existe", "Ninguna"));
            esperarError("insertar en el hotel 9999", () -> dao.insertar(9999, sinHotel));
        } catch (GestionHotelesException e) {
            System.out.println("ERROR inesperado: " + e.getMessage());
        }

        // Limpieza: se borra la habitación de prueba (JPA borra también la subtabla)
        if (id > 0) {
            try (EntityManager em = GestorJPA.crearEntityManager()) {
                em.getTransaction().begin();
                em.remove(em.find(Habitacion.class, id));
                em.getTransaction().commit();
                System.out.println("limpieza: habitación " + id + " borrada");
            } catch (PersistenciaException e) {
                System.out.println("ERROR al borrar la habitación de prueba: " + e.getMessage());
            }
        }
    }

    /**
     * Busca habitaciones libres en las fechas de una reserva confirmada y
     * comprueba que las habitaciones de esa reserva no aparecen.
     */
    private static void comprobarOcupadas(HabitacionDAO dao, int idReserva) throws PersistenciaException {
        List<Reserva> encontradas;
        try (EntityManager em = GestorJPA.crearEntityManager()) {
            // JOIN FETCH: las habitaciones son perezosas y el EntityManager se cierra aquí
            encontradas = em.createQuery("SELECT DISTINCT r FROM Reserva r"
                            + " JOIN FETCH r.habitaciones WHERE r.id = :id", Reserva.class)
                    .setParameter("id", idReserva)
                    .getResultList();
        }
        if (encontradas.isEmpty()) {
            System.out.println("comprobarOcupadas: no existe la reserva " + idReserva
                    + " (vuelve a ejecutar datos_prueba.sql)");
            return;
        }
        Reserva reserva = encontradas.get(0);
        List<Integer> ocupadas = new ArrayList<>();
        for (Habitacion h : reserva.getHabitaciones()) {
            ocupadas.add(h.getNumero());
        }
        List<Integer> libres = new ArrayList<>();
        for (Habitacion h : dao.buscarDisponibles(reserva.getHotel().getId(),
                reserva.getFechaEntrada(), reserva.getFechaSalida())) {
            libres.add(h.getNumero());
        }
        boolean correcto = libres.stream().noneMatch(ocupadas::contains);
        System.out.println("buscarDisponibles(" + reserva.getHotel().getId() + ", "
                + reserva.getFechaEntrada() + ", " + reserva.getFechaSalida() + "): números " + libres
                + " · ocupadas por la reserva " + idReserva + ": " + ocupadas
                + (correcto ? " · OK, no aparecen" : " · FALLO, aparecen como libres"));
    }

    /** Operación de prueba que puede lanzar las excepciones del proyecto. */
    private interface Operacion {
        void ejecutar() throws GestionHotelesException;
    }

    /** Ejecuta una operación que debe fallar y muestra qué excepción ha llegado. */
    private static void esperarError(String descripcion, Operacion operacion) {
        try {
            operacion.ejecutar();
            System.out.println(descripcion + ": ERROR, no ha fallado");
        } catch (GestionHotelesException e) {
            System.out.println(descripcion + ": " + e.getClass().getSimpleName()
                    + " · " + e.getMessage());
        }
    }
}
