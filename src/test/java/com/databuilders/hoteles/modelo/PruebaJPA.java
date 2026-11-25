package com.databuilders.hoteles.modelo;

import com.databuilders.hoteles.excepciones.PersistenciaException;
import com.databuilders.hoteles.modelo.dao.jpa.GestorJPA;
import jakarta.persistence.EntityManager;

/**
 * Comprobación manual de la configuración de JPA: se ejecuta con el botón de
 * play de IntelliJ (tiene un main), igual que PruebaConexionBD.
 *
 * Arranca la fábrica de JPA con persistence.xml y db.properties y hace una
 * consulta nativa a MySQL a través de un EntityManager. Después lee datos
 * con las entidades ya mapeadas (Cliente, Hotel, Habitacion, Reserva): si funciona, el mapeo
 * encaja con las tablas de gestor_hotel.sql.
 *
 * No es una prueba JUnit por el mismo motivo que PruebaConexionBD: necesita
 * un MySQL en marcha y un db.properties propio.
 *
 * Creada con ayuda de IA (Claude) en el Producto 4.
 */
public class PruebaJPA {

    public static void main(String[] args) {
        try (EntityManager em = GestorJPA.crearEntityManager()) {
            Object[] fila = (Object[]) em
                    .createNativeQuery("SELECT VERSION(), DATABASE()")
                    .getSingleResult();

            System.out.println("JPA (Hibernate) iniciado correctamente.");
            System.out.println("Versión del servidor: " + fila[0]);
            System.out.println("Base de datos: " + fila[1]);

            // find: busca por clave primaria y devuelve el objeto (o null)
            Cliente cliente = em.find(Cliente.class, 1);
            System.out.println("Cliente 1: " + (cliente == null ? "no existe"
                    : cliente.getNombre() + " " + cliente.getApellidos()));

            // JPQL: consulta sobre las entidades (Hotel), no sobre las tablas
            Long hoteles = em.createQuery("SELECT COUNT(h) FROM Hotel h", Long.class)
                    .getSingleResult();
            System.out.println("Hoteles: " + hoteles);

            // Herencia: se pide una Habitacion y JPA devuelve la subclase
            // correcta (en datos_prueba.sql, la habitación 4 es la suite 301)
            Habitacion habitacion = em.find(Habitacion.class, 4);
            System.out.println("Habitación 4: " + (habitacion == null ? "no existe"
                    : habitacion.getClass().getSimpleName() + " · " + habitacion));

            Long habitaciones = em.createQuery("SELECT COUNT(h) FROM Habitacion h", Long.class)
                    .getSingleResult();
            System.out.println("Habitaciones: " + habitaciones);

            // Relaciones: la reserva trae su cliente y su hotel (@ManyToOne) y,
            // al pedirlas con el EntityManager abierto, sus habitaciones
            // (@ManyToMany perezosa, a través de reserva_habitacion)
            Reserva reserva = em.find(Reserva.class, 2);
            if (reserva == null) {
                System.out.println("Reserva 2: no existe");
            } else {
                System.out.println("Reserva 2: " + reserva);
                for (Habitacion h : reserva.getHabitaciones()) {
                    System.out.println("   " + h);
                }
            }

            Long confirmadas = em.createQuery(
                    "SELECT COUNT(r) FROM Reserva r WHERE r.estado = :estado", Long.class)
                    .setParameter("estado", EstadoReserva.CONFIRMADA)
                    .getSingleResult();
            System.out.println("Reservas confirmadas: " + confirmadas);

        } catch (PersistenciaException e) {
            System.out.println("Error al iniciar JPA: " + e.getMessage());
        } finally {
            GestorJPA.cerrar();
        }
    }
}
