package com.databuilders.hoteles.modelo.dao.jpa;

import com.databuilders.hoteles.excepciones.PersistenciaException;
import com.databuilders.hoteles.modelo.dao.ConexionBD;
import jakarta.persistence.EntityManager;
import jakarta.persistence.EntityManagerFactory;
import jakarta.persistence.Persistence;
import jakarta.persistence.PersistenceException;

import java.sql.SQLException;
import java.util.HashMap;
import java.util.Map;
import java.util.Properties;
import java.util.logging.Filter;
import java.util.logging.Handler;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * Clase de utilidad que gestiona el acceso a la base de datos con JPA. Es el
 * equivalente de ConexionBD para la versión JPA de los DAO.
 *
 * - La EntityManagerFactory se crea una sola vez, la primera vez que se pide,
 *   y la comparte toda la aplicación: crearla es costoso (lee el mapeo de las
 *   entidades, se conecta y valida el esquema).
 * - Cada operación de los DAO pide su propio EntityManager y lo cierra al
 *   terminar, igual que en JDBC se abría una conexión por operación.
 * - Los datos de conexión se leen de db.properties (a través de ConexionBD),
 *   así que no están en persistence.xml ni en Git.
 * - Si JPA no puede arrancar (MySQL parado, contraseña incorrecta, entidades
 *   que no encajan con las tablas...), el error se convierte en
 *   PersistenciaException para que la vista lo muestre sin cerrar el programa.
 *
 * Creada con ayuda de IA (Claude) en el Producto 4.
 */
public final class GestorJPA {

    /** Nombre de la unidad de persistencia de persistence.xml. */
    private static final String UNIDAD_PERSISTENCIA = "gestorHotel";

    /*
     * Hibernate escribe sus mensajes con java.util.logging. Al arrancar saca
     * varios mensajes informativos y un aviso de que usa su pool de conexiones
     * propio, que no está pensado para producción; en una aplicación de
     * consola ensucian el menú. Se guardan los Logger en campos porque
     * java.util.logging solo mantiene referencias débiles: si no, el
     * recolector de basura podría eliminarlos y se perdería el nivel.
     */
    private static final Logger LOG_HIBERNATE = Logger.getLogger("org.hibernate");
    private static final Logger LOG_POOL = Logger.getLogger("org.hibernate.orm.connections.pooling");

    /*
     * Cuando MySQL rechaza una sentencia (por ejemplo, un email repetido),
     * Hibernate escribe el error como aviso antes de lanzar la excepción. Los
     * DAO ya tratan esas excepciones y la vista muestra un mensaje claro, así
     * que el aviso solo duplicaría el error en la consola. Esos avisos los
     * escribe la clase SqlExceptionHelper de Hibernate: se descartan con un
     * filtro por clase de origen, que no depende del nombre interno del
     * registro (añadido en el Producto 4 tras probar ClienteDAOJpa).
     */
    private static final String ORIGEN_ERRORES_SQL =
            "org.hibernate.engine.jdbc.spi.SqlExceptionHelper";

    /** Fábrica compartida; null hasta que se pide por primera vez. */
    private static EntityManagerFactory fabrica;

    /** Clase de utilidad: no se crean objetos, solo se usan sus métodos estáticos. */
    private GestorJPA() {
    }

    /**
     * Devuelve la fábrica de EntityManager, creándola la primera vez.
     * synchronized: si dos hilos llegaran a la vez, solo uno la crea.
     *
     * @throws PersistenciaException si falta db.properties o JPA no puede arrancar
     */
    public static synchronized EntityManagerFactory getFabrica() throws PersistenciaException {
        if (fabrica == null) {
            silenciarMensajes();

            Properties datos;
            try {
                datos = ConexionBD.leerConfiguracion();
            } catch (SQLException e) {
                throw new PersistenciaException(e.getMessage(), e);
            }

            // Propiedades estándar de JPA para la conexión; se suman a las de
            // persistence.xml. HashMap y no Map.of: la contraseña puede estar vacía.
            Map<String, Object> conexion = new HashMap<>();
            conexion.put("jakarta.persistence.jdbc.url", datos.getProperty(ConexionBD.CLAVE_URL));
            conexion.put("jakarta.persistence.jdbc.user", datos.getProperty(ConexionBD.CLAVE_USUARIO));
            conexion.put("jakarta.persistence.jdbc.password", datos.getProperty(ConexionBD.CLAVE_PASSWORD));

            try {
                fabrica = Persistence.createEntityManagerFactory(UNIDAD_PERSISTENCIA, conexion);
            } catch (PersistenceException e) {
                throw new PersistenciaException("No se ha podido iniciar JPA: "
                        + causaOriginal(e).getMessage(), e);
            }
        }
        return fabrica;
    }

    /**
     * Crea un EntityManager nuevo para una operación. Quien lo pide debe
     * cerrarlo al terminar (try-with-resources: EntityManager es AutoCloseable).
     *
     * @throws PersistenciaException si JPA no puede arrancar
     */
    public static EntityManager crearEntityManager() throws PersistenciaException {
        return getFabrica().createEntityManager();
    }

    /**
     * Cierra la fábrica y libera sus conexiones. Se llama al salir del programa.
     * Si después se vuelve a pedir, se crea de nuevo.
     */
    public static synchronized void cerrar() {
        if (fabrica != null) {
            if (fabrica.isOpen()) {
                fabrica.close();
            }
            fabrica = null;
        }
    }

    /**
     * Deja solo los avisos de Hibernate y oculta el del pool de conexiones y
     * los de errores de SQL que ya tratan los DAO.
     */
    private static void silenciarMensajes() {
        LOG_HIBERNATE.setLevel(Level.WARNING);
        LOG_POOL.setLevel(Level.SEVERE);

        // Filtro en las salidas del registro raíz (la consola): deja pasar
        // todo salvo los mensajes que vienen de SqlExceptionHelper. Si la
        // salida ya tenía un filtro, se respeta.
        for (Handler salida : Logger.getLogger("").getHandlers()) {
            Filter anterior = salida.getFilter();
            salida.setFilter(registro ->
                    !ORIGEN_ERRORES_SQL.equals(registro.getSourceClassName())
                            && (anterior == null || anterior.isLoggable(registro)));
        }
    }

    /**
     * Las excepciones de Hibernate suelen envolver la causa real (por ejemplo,
     * el error de MySQL). Se busca la más interna para dar un mensaje útil.
     */
    private static Throwable causaOriginal(Throwable e) {
        Throwable causa = e;
        while (causa.getCause() != null && causa.getCause() != causa) {
            causa = causa.getCause();
        }
        return causa;
    }
}
