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
 * con las entidades ya mapeadas (Cliente, Hotel): si funciona, el mapeo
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

        } catch (PersistenciaException e) {
            System.out.println("Error al iniciar JPA: " + e.getMessage());
        } finally {
            GestorJPA.cerrar();
        }
    }
}
