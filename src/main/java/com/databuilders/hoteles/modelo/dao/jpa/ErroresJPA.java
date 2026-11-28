package com.databuilders.hoteles.modelo.dao.jpa;

import com.databuilders.hoteles.excepciones.PersistenciaException;
import jakarta.persistence.EntityTransaction;

import java.sql.SQLException;

/**
 * Apoyo común de los DAO JPA para tratar los errores.
 *
 * Con JPA, los errores de MySQL no llegan como SQLException: Hibernate los
 * envuelve en una PersistenceException (o en una RollbackException si salen al
 * confirmar la transacción). La SQLException original sigue dentro, en la
 * cadena de causas, y es la que tiene el código de MySQL (1062, 1451...).
 * Esta clase la busca para que cada DAO pueda traducir a las excepciones del
 * proyecto los errores que son reglas de la aplicación, igual que hace
 * ErroresSQL en los DAO JDBC.
 *
 * Visibilidad de paquete: solo la usan las clases de este paquete.
 *
 * Creada con ayuda de IA (Claude) en el Producto 4.
 */
final class ErroresJPA {

    /** Valor repetido en una clave única (por ejemplo, el email del cliente). */
    static final int CLAVE_DUPLICADA = 1062;
    /** No se puede borrar una fila porque otra tabla apunta a ella. */
    static final int FILA_REFERENCIADA = 1451;
    /** La clave foránea apunta a una fila que no existe (por ejemplo, un hotel). */
    static final int REFERENCIA_INEXISTENTE = 1452;

    private ErroresJPA() {
    }

    /**
     * Código de error de MySQL de la SQLException que haya en la cadena de
     * causas, o 0 si no hay ninguna (por ejemplo, un error del propio JPA).
     * & 0xFFFF: igual que en ErroresSQL, para que el código sea el mismo con
     * cualquier driver.
     */
    static int codigo(Throwable error) {
        for (Throwable causa = error; causa != null; causa = causa.getCause()) {
            if (causa instanceof SQLException sql) {
                return sql.getErrorCode() & 0xFFFF;
            }
            if (causa.getCause() == causa) {
                break;
            }
        }
        return 0;
    }

    /**
     * Deshace la transacción si sigue abierta. Se llama en los catch: si algo
     * falla a mitad, no debe quedar ningún cambio a medias.
     */
    static void deshacer(EntityTransaction transaccion) {
        if (transaccion != null && transaccion.isActive()) {
            transaccion.rollback();
        }
    }

    /** Convierte un error que no es una regla de la aplicación en PersistenciaException. */
    static PersistenciaException persistencia(String operacion, Throwable error) {
        return new PersistenciaException("Error de la base de datos al " + operacion
                + ": " + mensajeOriginal(error), error);
    }

    /**
     * Patrón de LIKE para buscar el texto en cualquier parte, con % y _
     * escapados para que el usuario no pueda usarlos como comodines (igual que
     * ErroresSQL.patronContiene en JDBC). El texto va siempre como parámetro de
     * la consulta, nunca pegado dentro de ella.
     */
    static String patronContiene(String texto) {
        String escapado = texto.replace("\\", "\\\\")
                .replace("%", "\\%")
                .replace("_", "\\_");
        return "%" + escapado + "%";
    }

    /** Mensaje de la causa más interna, que suele ser el de MySQL. */
    private static String mensajeOriginal(Throwable error) {
        Throwable causa = error;
        while (causa.getCause() != null && causa.getCause() != causa) {
            causa = causa.getCause();
        }
        return causa.getMessage();
    }
}
