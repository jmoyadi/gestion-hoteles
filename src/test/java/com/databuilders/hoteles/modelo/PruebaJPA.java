package com.databuilders.hoteles.modelo;

import com.databuilders.hoteles.excepciones.PersistenciaException;
import com.databuilders.hoteles.modelo.dao.jpa.GestorJPA;
import jakarta.persistence.EntityManager;

/**
 * Comprobación manual de la configuración de JPA: se ejecuta con el botón de
 * play de IntelliJ (tiene un main), igual que PruebaConexionBD.
 *
 * Arranca la fábrica de JPA con persistence.xml y db.properties y hace una
 * consulta nativa a MySQL a través de un EntityManager. Si funciona, la
 * configuración es correcta antes de mapear ninguna entidad.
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

        } catch (PersistenciaException e) {
            System.out.println("Error al iniciar JPA: " + e.getMessage());
        } finally {
            GestorJPA.cerrar();
        }
    }
}
