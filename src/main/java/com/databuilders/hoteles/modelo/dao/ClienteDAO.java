package com.databuilders.hoteles.modelo.dao;

import com.databuilders.hoteles.excepciones.ElementoDuplicadoException;
import com.databuilders.hoteles.excepciones.ElementoNoEncontradoException;
import com.databuilders.hoteles.excepciones.OperacionNoPermitidaException;
import com.databuilders.hoteles.excepciones.PersistenciaException;
import com.databuilders.hoteles.modelo.Cliente;

import java.util.List;

/**
 * Operaciones de persistencia de los clientes (patrón DAO).
 *
 * La interfaz solo dice QUÉ se puede hacer, no CÓMO: no aparece ni SQL ni
 * JDBC, y los errores son las excepciones del proyecto, no SQLException.
 * Así Datos no depende de MySQL, y en el Producto 4 bastará con escribir
 * otra implementación (JPA) sin cambiar ni esta interfaz ni Datos.
 *
 * Los objetos que devuelve no llevan cargadas sus reservas: las reservas de
 * un cliente se piden a ReservaDAO.
 *
 * Interfaz diseñada con ayuda de IA (Claude) en el Producto 3.
 */
public interface ClienteDAO {

    /**
     * Guarda un cliente nuevo.
     *
     * @return el id que ha generado la base de datos
     * @throws ElementoDuplicadoException si ya hay un cliente con ese email
     */
    int insertar(Cliente cliente) throws ElementoDuplicadoException, PersistenciaException;

    /**
     * Guarda los cambios de nombre, apellidos y email de un cliente existente.
     *
     * @throws ElementoNoEncontradoException si no hay ningún cliente con ese id
     * @throws ElementoDuplicadoException    si el nuevo email ya es de otro cliente
     */
    void actualizar(Cliente cliente) throws ElementoNoEncontradoException,
            ElementoDuplicadoException, PersistenciaException;

    /**
     * Borra un cliente.
     *
     * @throws ElementoNoEncontradoException si no hay ningún cliente con ese id
     * @throws OperacionNoPermitidaException si tiene reservas (la base de datos no lo permite)
     */
    void eliminar(int id) throws ElementoNoEncontradoException,
            OperacionNoPermitidaException, PersistenciaException;

    /** @throws ElementoNoEncontradoException si no hay ningún cliente con ese id */
    Cliente buscarPorId(int id) throws ElementoNoEncontradoException, PersistenciaException;

    /** Todos los clientes, ordenados por id (orden de alta). */
    List<Cliente> listar() throws PersistenciaException;

    /** Clientes cuyo nombre o apellidos contienen el texto (sin distinguir mayúsculas). */
    List<Cliente> buscarPorNombre(String texto) throws PersistenciaException;

    /** Indica si el cliente tiene alguna reserva, en cualquier estado. */
    boolean tieneReservas(int id) throws PersistenciaException;
}
