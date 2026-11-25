package com.databuilders.hoteles.modelo.dao;

import java.io.IOException;
import java.io.InputStream;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.util.Properties;

/**
 * Clase de utilidad para obtener conexiones con la base de datos MySQL.
 *
 * Los datos de conexión (URL, usuario y contraseña) no están en el código:
 * se leen del archivo db.properties, que cada miembro del grupo tiene en
 * src/main/resources con sus propios datos. Ese archivo no se sube a Git
 * (está en .gitignore); en el repositorio solo está la plantilla
 * db.properties.example.
 *
 * El archivo se busca en el classpath (getResourceAsStream) y no con una ruta
 * relativa: así funciona igual al ejecutar desde IntelliJ, desde Maven o desde
 * un JAR, sin depender de la carpeta desde la que se lance el programa.
 *
 * Cada llamada a obtenerConexion() abre una conexión nueva. Quien la pide
 * (los DAO) la cierra al terminar con try-with-resources. Para una aplicación
 * de consola de un solo usuario es lo más sencillo y evita que una conexión
 * caducada o una transacción a medias afecte a la operación siguiente.
 *
 * Carga desde el classpath y comprobación de claves añadidas con ayuda de
 * IA (Claude) en el Producto 3.
 */
public final class ConexionBD {

    /** Nombre del archivo de configuración dentro de src/main/resources. */
    private static final String ARCHIVO_CONFIGURACION = "db.properties";

    public static final String CLAVE_URL = "db.url";
    public static final String CLAVE_USUARIO = "db.username";
    public static final String CLAVE_PASSWORD = "db.password";

    /** Configuración leída la primera vez que se pide una conexión. */
    private static Properties configuracion;

    /** Clase de utilidad: no se crean objetos, solo se usan sus métodos estáticos. */
    private ConexionBD() {
    }

    /**
     * Abre una conexión nueva con la base de datos.
     *
     * @return la conexión; el que la pide debe cerrarla (try-with-resources)
     * @throws SQLException si falta la configuración o MySQL rechaza la conexión
     *                      (servidor parado, usuario o contraseña incorrectos...)
     */
    public static Connection obtenerConexion() throws SQLException {
        Properties datos = cargarConfiguracion();
        return DriverManager.getConnection(
                datos.getProperty(CLAVE_URL),
                datos.getProperty(CLAVE_USUARIO),
                datos.getProperty(CLAVE_PASSWORD));
    }

    /**
     * Devuelve una copia de la configuración de db.properties (URL, usuario y
     * contraseña). La usa GestorJPA (Producto 4) para que JDBC y JPA lean el
     * mismo archivo, con las mismas comprobaciones y los mismos mensajes.
     * Es una copia para que nadie pueda modificar la configuración compartida.
     *
     * @return las propiedades de conexión (claves CLAVE_URL, CLAVE_USUARIO y
     *         CLAVE_PASSWORD)
     * @throws SQLException si falta db.properties o alguna de sus claves
     */
    public static Properties leerConfiguracion() throws SQLException {
        Properties copia = new Properties();
        copia.putAll(cargarConfiguracion());
        return copia;
    }

    /**
     * Lee db.properties del classpath la primera vez y lo guarda para las
     * siguientes. Comprueba que estén las tres claves para dar un mensaje
     * claro en lugar del error genérico del driver.
     * synchronized: si dos hilos llegaran a la vez, solo uno lee el archivo.
     */
    private static synchronized Properties cargarConfiguracion() throws SQLException {
        if (configuracion != null) {
            return configuracion;
        }

        Properties datos = new Properties();
        try (InputStream archivo = ConexionBD.class.getClassLoader()
                .getResourceAsStream(ARCHIVO_CONFIGURACION)) {
            if (archivo == null) {
                throw new SQLException("No se encuentra " + ARCHIVO_CONFIGURACION
                        + " en src/main/resources: copia db.properties.example"
                        + " con ese nombre y pon tus datos de MySQL.");
            }
            datos.load(archivo);
        } catch (IOException e) {
            throw new SQLException("No se ha podido leer " + ARCHIVO_CONFIGURACION + ".", e);
        }

        // La contraseña puede estar vacía (usuario sin contraseña), pero la
        // clave tiene que existir; la URL y el usuario no pueden estar vacíos.
        comprobarClave(datos, CLAVE_URL, false);
        comprobarClave(datos, CLAVE_USUARIO, false);
        comprobarClave(datos, CLAVE_PASSWORD, true);

        configuracion = datos;
        return configuracion;
    }

    private static void comprobarClave(Properties datos, String clave, boolean puedeEstarVacia)
            throws SQLException {
        String valor = datos.getProperty(clave);
        if (valor == null || (!puedeEstarVacia && valor.isBlank())) {
            throw new SQLException("Falta la clave " + clave + " en "
                    + ARCHIVO_CONFIGURACION + ".");
        }
    }
}
