package com.databuilders.hoteles.modelo;

import com.databuilders.hoteles.excepciones.GestionHotelesException;
import com.databuilders.hoteles.excepciones.PersistenciaException;
import com.databuilders.hoteles.modelo.dao.ClienteDAO;
import com.databuilders.hoteles.modelo.dao.HabitacionDAO;
import com.databuilders.hoteles.modelo.dao.HotelDAO;
import com.databuilders.hoteles.modelo.dao.ReservaDAO;
import com.databuilders.hoteles.modelo.dao.jpa.ClienteDAOJpa;
import com.databuilders.hoteles.modelo.dao.jpa.GestorJPA;
import com.databuilders.hoteles.modelo.dao.jpa.HabitacionDAOJpa;
import com.databuilders.hoteles.modelo.dao.jpa.HotelDAOJpa;
import com.databuilders.hoteles.modelo.dao.jpa.ReservaDAOJpa;
import jakarta.persistence.EntityManager;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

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
            probarHabitaciones();
            probarReservas();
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

    private static void probarHabitaciones() {
        System.out.println("=== HabitacionDAOJpa ===");
        HabitacionDAO dao = new HabitacionDAOJpa();
        LocalDate hoy = LocalDate.now();
        int id = 0;
        try {
            // Alta de una Suite en el hotel 1: un solo persist, dos INSERT
            Hotel hotel = new HotelDAOJpa().buscarPorId(1);
            Suite nueva = new Suite(999, 2, 300.0, true, 1);
            nueva.asignarHotel(hotel);      // lo mismo que hace Datos antes de guardar
            id = dao.insertar(1, nueva);
            System.out.println("insertar: ID " + id + " (en el objeto: " + nueva.getId() + ")");

            System.out.println("listarPorHotel(1):");
            for (Habitacion h : dao.listarPorHotel(1)) {
                System.out.println("   " + h.getClass().getSimpleName() + " · " + h);
            }
            System.out.print("buscarDisponibles(1, hoy, mañana): números");
            for (Habitacion h : dao.buscarDisponibles(1, hoy, hoy.plusDays(1))) {
                System.out.print(" " + h.getNumero());
            }
            System.out.println();

            // Comprobación que no depende del día: con las fechas de la reserva 2
            // (siempre futura en datos_prueba.sql), sus habitaciones no pueden salir libres
            comprobarOcupadas(dao, 2);

            // Número repetido en el mismo hotel
            Estandar repetida = new Estandar(999, 2, 50.0, true, false);
            repetida.asignarHotel(hotel);
            esperarError("insertar número repetido (999)", () -> dao.insertar(1, repetida));

            // Hotel que no existe
            Estandar sinHotel = new Estandar(998, 2, 50.0, true, false);
            sinHotel.asignarHotel(new Hotel(9999, "No existe", "Ninguna"));
            esperarError("insertar en el hotel 9999", () -> dao.insertar(9999, sinHotel));
        } catch (GestionHotelesException e) {
            System.out.println("ERROR inesperado: " + e.getMessage());
        }

        // Limpieza: se borra la habitación de prueba (JPA borra también la subtabla)
        if (id > 0) {
            try (EntityManager em = GestorJPA.crearEntityManager()) {
                em.getTransaction().begin();
                em.remove(em.find(Habitacion.class, id));
                em.getTransaction().commit();
                System.out.println("limpieza: habitación " + id + " borrada");
            } catch (PersistenciaException e) {
                System.out.println("ERROR al borrar la habitación de prueba: " + e.getMessage());
            }
        }
    }

    private static void probarReservas() {
        System.out.println("=== ReservaDAOJpa ===");
        ReservaDAO dao = new ReservaDAOJpa();
        LocalDate hoy = LocalDate.now();
        int id = 0;
        try {
            // Consultas (JOIN FETCH de las habitaciones)
            System.out.println("listar: " + dao.listar().size() + " reserva(s)");
            Reserva dos = dao.buscarPorId(2);
            System.out.println("buscarPorId(2): " + dos + " · habitaciones " + numerosDe(dos));
            System.out.println("buscarPorCliente(1): " + dao.buscarPorCliente(1).size()
                    + " · buscarPorHotel(1): " + dao.buscarPorHotel(1).size()
                    + " · buscarPorEstado(CONFIRMADA): " + dao.buscarPorEstado(EstadoReserva.CONFIRMADA).size()
                    + " · buscarPorFechaEntrada(" + dos.getFechaEntrada() + "): "
                    + dao.buscarPorFechaEntrada(dos.getFechaEntrada()).size());

            // Alta: la suite 301 del hotel 1 dentro de 60 días (2 noches)
            Cliente cliente = new ClienteDAOJpa().buscarPorId(1);
            Hotel hotel = conHabitaciones(new HotelDAOJpa().buscarPorId(1));
            Reserva nueva = new Reserva(hoy.plusDays(60), hoy.plusDays(62), 2, cliente, hotel,
                    List.of(habitacionNumero(hotel, 301)));
            id = dao.insertar(nueva);
            System.out.println("insertar: ID " + id + " (en el objeto: " + nueva.getId() + ") · "
                    + dao.buscarPorId(id));

            // La misma suite en fechas que se solapan
            Reserva solapada = new Reserva(hoy.plusDays(61), hoy.plusDays(63), 2, cliente, hotel,
                    List.of(habitacionNumero(hotel, 301)));
            esperarError("insertar con la 301 ocupada", () -> dao.insertar(solapada));

            // Modificar: se alarga a 5 noches y 3 personas (como Datos.modificarReserva)
            Reserva leida = dao.buscarPorId(id);
            Hotel suHotel = conHabitaciones(leida.getHotel());
            leida.modificar(hoy.plusDays(60), hoy.plusDays(65), 3,
                    List.of(habitacionNumero(suHotel, 301)));
            dao.modificar(leida);
            System.out.println("modificar: " + dao.buscarPorId(id));

            // Modificar a la 201 en las fechas de la reserva 2: está ocupada
            esperarError("modificar a la 201 en las fechas de la reserva 2", () -> {
                leida.modificar(dos.getFechaEntrada(), dos.getFechaSalida(), 2,
                        List.of(habitacionNumero(suHotel, 201)));
                dao.modificar(leida);
            });

            // Cancelar
            final int idPrueba = id;
            dao.cancelar(idPrueba);
            System.out.println("cancelar: estado " + dao.buscarPorId(idPrueba).getEstado());
            esperarError("cancelar otra vez", () -> dao.cancelar(idPrueba));
            esperarError("cancelar la 9999", () -> dao.cancelar(9999));

            // Finalizar: pasa a FINALIZADA las confirmadas con la salida ya pasada
            System.out.println("finalizarPasadas: " + dao.finalizarPasadas() + " reserva(s) finalizada(s)");
        } catch (GestionHotelesException e) {
            System.out.println("ERROR inesperado: " + e.getClass().getSimpleName() + " · " + e.getMessage());
        }

        // Limpieza: se borra la reserva de prueba (JPA borra también sus filas de reserva_habitacion)
        if (id > 0) {
            try (EntityManager em = GestorJPA.crearEntityManager()) {
                em.getTransaction().begin();
                em.remove(em.find(Reserva.class, id));
                em.getTransaction().commit();
                System.out.println("limpieza: reserva " + id + " borrada");
            } catch (PersistenciaException e) {
                System.out.println("ERROR al borrar la reserva de prueba: " + e.getMessage());
            }
        }
    }

    /** Añade al hotel sus habitaciones, como Datos.cargarHabitaciones (Reserva las necesita para validarse). */
    private static Hotel conHabitaciones(Hotel hotel) throws GestionHotelesException {
        for (Habitacion habitacion : new HabitacionDAOJpa().listarPorHotel(hotel.getId())) {
            hotel.agregarHabitacion(habitacion);
        }
        return hotel;
    }

    /** La habitación del hotel con ese número de puerta. */
    private static Habitacion habitacionNumero(Hotel hotel, int numero) {
        for (Habitacion habitacion : hotel.getHabitaciones()) {
            if (habitacion.getNumero() == numero) {
                return habitacion;
            }
        }
        throw new IllegalStateException("El hotel " + hotel.getId() + " no tiene la habitación "
                + numero + " (vuelve a ejecutar datos_prueba.sql)");
    }

    private static List<Integer> numerosDe(Reserva reserva) {
        List<Integer> numeros = new ArrayList<>();
        for (Habitacion habitacion : reserva.getHabitaciones()) {
            numeros.add(habitacion.getNumero());
        }
        return numeros;
    }

    /**
     * Busca habitaciones libres en las fechas de una reserva confirmada y
     * comprueba que las habitaciones de esa reserva no aparecen.
     */
    private static void comprobarOcupadas(HabitacionDAO dao, int idReserva) throws PersistenciaException {
        List<Reserva> encontradas;
        try (EntityManager em = GestorJPA.crearEntityManager()) {
            // JOIN FETCH: las habitaciones son perezosas y el EntityManager se cierra aquí
            encontradas = em.createQuery("SELECT DISTINCT r FROM Reserva r"
                            + " JOIN FETCH r.habitaciones WHERE r.id = :id", Reserva.class)
                    .setParameter("id", idReserva)
                    .getResultList();
        }
        if (encontradas.isEmpty()) {
            System.out.println("comprobarOcupadas: no existe la reserva " + idReserva
                    + " (vuelve a ejecutar datos_prueba.sql)");
            return;
        }
        Reserva reserva = encontradas.get(0);
        List<Integer> ocupadas = new ArrayList<>();
        for (Habitacion h : reserva.getHabitaciones()) {
            ocupadas.add(h.getNumero());
        }
        List<Integer> libres = new ArrayList<>();
        for (Habitacion h : dao.buscarDisponibles(reserva.getHotel().getId(),
                reserva.getFechaEntrada(), reserva.getFechaSalida())) {
            libres.add(h.getNumero());
        }
        boolean correcto = libres.stream().noneMatch(ocupadas::contains);
        System.out.println("buscarDisponibles(" + reserva.getHotel().getId() + ", "
                + reserva.getFechaEntrada() + ", " + reserva.getFechaSalida() + "): números " + libres
                + " · ocupadas por la reserva " + idReserva + ": " + ocupadas
                + (correcto ? " · OK, no aparecen" : " · FALLO, aparecen como libres"));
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
