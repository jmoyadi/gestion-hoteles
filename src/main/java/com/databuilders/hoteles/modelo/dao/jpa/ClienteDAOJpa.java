package com.databuilders.hoteles.modelo.dao.jpa;

import com.databuilders.hoteles.excepciones.ElementoDuplicadoException;
import com.databuilders.hoteles.excepciones.ElementoNoEncontradoException;
import com.databuilders.hoteles.excepciones.OperacionNoPermitidaException;
import com.databuilders.hoteles.excepciones.PersistenciaException;
import com.databuilders.hoteles.modelo.Cliente;
import com.databuilders.hoteles.modelo.dao.ClienteDAO;
import jakarta.persistence.EntityManager;
import jakarta.persistence.EntityTransaction;
import jakarta.persistence.PersistenceException;

import java.util.List;

/**
 * Implementación JPA de ClienteDAO: la misma interfaz que ClienteDAOJdbc,
 * pero sin SQL. Se trabaja con objetos Cliente y el EntityManager genera las
 * sentencias.
 *
 * - Cada método pide su propio EntityManager a GestorJPA y lo cierra al
 *   terminar (try-with-resources), igual que en JDBC se abría una conexión
 *   por operación.
 * - Las operaciones que modifican datos (insertar, actualizar, eliminar) van
 *   en una transacción: begin, commit y, si algo falla, rollback. Las
 *   consultas no la necesitan.
 * - Las consultas son JPQL (sobre la entidad Cliente, no sobre la tabla) con
 *   parámetros con nombre (:texto, :id): los datos del usuario nunca se pegan
 *   en la consulta, así que no hay inyección SQL.
 * - Los errores de MySQL que son reglas de la aplicación (email repetido,
 *   cliente con reservas) se traducen a las excepciones del proyecto con
 *   ErroresJPA; el resto, a PersistenciaException.
 *
 * Creada con ayuda de IA (Claude) en el Producto 4.
 */
public class ClienteDAOJpa implements ClienteDAO {

    // La ordenación de la tabla (utf8mb4_0900_ai_ci) no distingue mayúsculas
    // ni tildes: "lopez" encuentra a "López", igual que en JDBC.
    private static final String LISTAR =
            "SELECT c FROM Cliente c ORDER BY c.id";
    private static final String BUSCAR_POR_NOMBRE =
            "SELECT c FROM Cliente c WHERE c.nombre LIKE :texto OR c.apellidos LIKE :texto"
                    + " ORDER BY c.id";
    private static final String CONTAR_RESERVAS =
            "SELECT COUNT(r) FROM Reserva r WHERE r.cliente.id = :id";

    @Override
    public int insertar(Cliente cliente) throws ElementoDuplicadoException, PersistenciaException {
        try (EntityManager em = GestorJPA.crearEntityManager()) {
            EntityTransaction transaccion = em.getTransaction();
            try {
                transaccion.begin();
                // persist: el objeto pasa a estar gestionado por JPA. Con el id
                // IDENTITY, el INSERT se ejecuta en este momento y JPA pone en
                // el objeto el id que ha generado MySQL.
                em.persist(cliente);
                transaccion.commit();
                return cliente.getId();

            } catch (PersistenceException e) {
                ErroresJPA.deshacer(transaccion);
                if (ErroresJPA.codigo(e) == ErroresJPA.CLAVE_DUPLICADA) {
                    throw emailRepetido(cliente);
                }
                throw ErroresJPA.persistencia("guardar el cliente", e);
            }
        }
    }

    @Override
    public void actualizar(Cliente cliente) throws ElementoNoEncontradoException,
            ElementoDuplicadoException, PersistenciaException {
        try (EntityManager em = GestorJPA.crearEntityManager()) {
            EntityTransaction transaccion = em.getTransaction();
            try {
                transaccion.begin();
                // Datos pasa un Cliente nuevo con el id del que se modifica.
                // Hay que comprobar antes que existe: merge, si no lo
                // encontrara, lo insertaría como cliente nuevo.
                if (em.find(Cliente.class, cliente.getId()) == null) {
                    transaccion.rollback();
                    throw noEncontrado(cliente.getId());
                }
                // merge: copia los datos del objeto sobre el cliente guardado;
                // el UPDATE se ejecuta al confirmar la transacción.
                em.merge(cliente);
                transaccion.commit();

            } catch (PersistenceException e) {
                ErroresJPA.deshacer(transaccion);
                if (ErroresJPA.codigo(e) == ErroresJPA.CLAVE_DUPLICADA) {
                    throw emailRepetido(cliente);
                }
                throw ErroresJPA.persistencia("modificar el cliente", e);
            }
        }
    }

    @Override
    public void eliminar(int id) throws ElementoNoEncontradoException,
            OperacionNoPermitidaException, PersistenciaException {
        try (EntityManager em = GestorJPA.crearEntityManager()) {
            EntityTransaction transaccion = em.getTransaction();
            try {
                transaccion.begin();
                Cliente cliente = em.find(Cliente.class, id);
                if (cliente == null) {
                    transaccion.rollback();
                    throw noEncontrado(id);
                }
                // remove: el DELETE se ejecuta al confirmar la transacción
                em.remove(cliente);
                transaccion.commit();

            } catch (PersistenceException e) {
                ErroresJPA.deshacer(transaccion);
                // La clave foránea de reserva (ON DELETE RESTRICT) impide
                // borrarlo. Datos ya lo comprueba antes con tieneReservas();
                // esto es la segunda barrera.
                if (ErroresJPA.codigo(e) == ErroresJPA.FILA_REFERENCIADA) {
                    throw new OperacionNoPermitidaException(
                            "No se puede eliminar el cliente porque tiene reservas registradas.");
                }
                throw ErroresJPA.persistencia("eliminar el cliente", e);
            }
        }
    }

    @Override
    public Cliente buscarPorId(int id) throws ElementoNoEncontradoException, PersistenciaException {
        try (EntityManager em = GestorJPA.crearEntityManager()) {
            // find: busca por clave primaria; devuelve null si no existe
            Cliente cliente = em.find(Cliente.class, id);
            if (cliente == null) {
                throw noEncontrado(id);
            }
            return cliente;
        } catch (PersistenceException e) {
            throw ErroresJPA.persistencia("consultar el cliente", e);
        }
    }

    @Override
    public List<Cliente> listar() throws PersistenciaException {
        try (EntityManager em = GestorJPA.crearEntityManager()) {
            return em.createQuery(LISTAR, Cliente.class).getResultList();
        } catch (PersistenceException e) {
            throw ErroresJPA.persistencia("consultar los clientes", e);
        }
    }

    @Override
    public List<Cliente> buscarPorNombre(String texto) throws PersistenciaException {
        try (EntityManager em = GestorJPA.crearEntityManager()) {
            return em.createQuery(BUSCAR_POR_NOMBRE, Cliente.class)
                    .setParameter("texto", ErroresJPA.patronContiene(texto.trim()))
                    .getResultList();
        } catch (PersistenceException e) {
            throw ErroresJPA.persistencia("consultar los clientes", e);
        }
    }

    @Override
    public boolean tieneReservas(int id) throws PersistenciaException {
        try (EntityManager em = GestorJPA.crearEntityManager()) {
            Long reservas = em.createQuery(CONTAR_RESERVAS, Long.class)
                    .setParameter("id", id)
                    .getSingleResult();
            return reservas > 0;
        } catch (PersistenceException e) {
            throw ErroresJPA.persistencia("consultar las reservas del cliente", e);
        }
    }

    private static ElementoNoEncontradoException noEncontrado(int id) {
        return new ElementoNoEncontradoException("No existe un cliente con el ID " + id + ".");
    }

    private static ElementoDuplicadoException emailRepetido(Cliente cliente) {
        return new ElementoDuplicadoException("Ya existe un cliente con el email "
                + cliente.getEmail() + ".");
    }
}
