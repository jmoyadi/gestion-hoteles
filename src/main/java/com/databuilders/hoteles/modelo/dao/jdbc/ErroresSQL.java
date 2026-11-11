package com.databuilders.hoteles.modelo.dao.jdbc;

import com.databuilders.hoteles.excepciones.PersistenciaException;

import java.sql.SQLException;

/**
 * Códigos de error de MySQL que usan los DAO JDBC y conversión del resto de
 * errores a PersistenciaException.
 *
 * Cada DAO traduce a la excepción del proyecto los errores que corresponden a
 * una regla de la aplicación (por ejemplo, el 1062 de un email repetido). Lo
 * que no es una regla (servidor parado, tabla inexistente...) acaba aquí.
 *
 * Visibilidad de paquete: solo la usan las clases de este paquete.
 *
 * Creada con ayuda de IA (Claude) en el Producto 3.
 */
final class ErroresSQL {

    /** Valor repetido en una clave única (por ejemplo, el email del cliente). */
    static final int CLAVE_DUPLICADA = 1062;
    /** No se puede borrar o cambiar una fila porque otra tabla apunta a ella. */
    static final int FILA_REFERENCIADA = 1451;
    /** La clave foránea apunta a una fila que no existe (por ejemplo, un hotel). */
    static final int REFERENCIA_INEXISTENTE = 1452;

    // Códigos propios de los procedimientos de gestor_hotel.sql (SIGNAL ... MYSQL_ERRNO)
    static final int DATOS_INVALIDOS = 50001;
    static final int NO_ENCONTRADO = 50002;
    static final int HABITACION_OCUPADA = 50003;
    static final int OPERACION_NO_PERMITIDA = 50004;

    private ErroresSQL() {
    }

    /**
     * Código de error de MySQL (MYSQL_ERRNO). El protocolo lo envía como un
     * número sin signo de 16 bits (0-65535), pero algunos drivers lo leen con
     * signo y los códigos propios mayores de 32767 llegan negativos (50002
     * llega como -15534). El & 0xFFFF lo deja siempre en positivo, así que
     * funciona igual con cualquier driver.
     */
    static int codigo(SQLException e) {
        return e.getErrorCode() & 0xFFFF;
    }

    /**
     * Texto del error que ha enviado MySQL (por ejemplo, el MESSAGE_TEXT de un
     * SIGNAL), sin el prefijo "(conn=N) " que añaden algunos drivers.
     */
    static String mensaje(SQLException e) {
        String texto = e.getMessage();
        return texto == null ? "" : texto.replaceFirst("^\\(conn=\\d+\\)\\s*", "");
    }

    /**
     * Error de base de datos que no es una regla de la aplicación.
     *
     * @param operacion qué se estaba haciendo, para el mensaje ("guardar el cliente")
     */
    static PersistenciaException persistencia(String operacion, SQLException e) {
        return new PersistenciaException("Error de la base de datos al " + operacion
                + ": " + e.getMessage(), e);
    }

    /**
     * Prepara un texto para buscarlo con LIKE '%texto%': los caracteres % y _
     * tienen significado especial en LIKE y se escapan con \ (el carácter de
     * escape por defecto de MySQL) para que se busquen tal cual.
     */
    static String patronContiene(String texto) {
        String escapado = texto.replace("\\", "\\\\")
                .replace("%", "\\%")
                .replace("_", "\\_");
        return "%" + escapado + "%";
    }
}
