package com.databuilders.hoteles.modelo;

import com.databuilders.hoteles.excepciones.GestionHotelesException;
import com.databuilders.hoteles.excepciones.PersistenciaException;
import com.databuilders.hoteles.modelo.dao.ClienteDAO;
import com.databuilders.hoteles.modelo.dao.HotelDAO;
import com.databuilders.hoteles.modelo.dao.jpa.ClienteDAOJpa;
import com.databuilders.hoteles.modelo.dao.jpa.GestorJPA;
import com.databuilders.hoteles.modelo.dao.jpa.HotelDAOJpa;
import jakarta.persistence.EntityManager;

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
