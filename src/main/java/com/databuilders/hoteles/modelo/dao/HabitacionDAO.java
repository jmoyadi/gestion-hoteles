package com.databuilders.hoteles.modelo.dao;

import com.databuilders.hoteles.excepciones.ElementoDuplicadoException;
import com.databuilders.hoteles.excepciones.ElementoNoEncontradoException;
import com.databuilders.hoteles.excepciones.PersistenciaException;
import com.databuilders.hoteles.modelo.Habitacion;

import java.time.LocalDate;
import java.util.List;

/**
 * Operaciones de persistencia de las habitaciones (patrón DAO).
 *
 * Trabaja con la clase abstracta Habitacion: la implementación se encarga de
 * guardar y leer la parte común (tabla habitacion) y la parte de cada
 * subclase (habitacion_estandar, habitacion_superior o habitacion_suite), y
 * de crear el objeto del tipo correcto al leer.
 *
 * Interfaz diseñada con ayuda de IA (Claude) en el Producto 3.
 */
public interface HabitacionDAO {

    /**
     * Guarda una habitación nueva en un hotel: una fila en habitacion y otra
     * en la tabla de su tipo, dentro de una misma transacción.
     *
     * @return el id que ha generado la base de datos
     * @throws ElementoNoEncontradoException si el hotel no existe
     * @throws ElementoDuplicadoException    si ese número ya existe en el hotel
     */
    int insertar(int idHotel, Habitacion habitacion) throws ElementoNoEncontradoException,
            ElementoDuplicadoException, PersistenciaException;

    /** Habitaciones de un hotel, ordenadas por id (orden de alta). */
    List<Habitacion> listarPorHotel(int idHotel) throws PersistenciaException;

    /**
     * Habitaciones de un hotel libres entre dos fechas: las que no tienen
     * ninguna reserva no cancelada que se solape con ellas.
     */
    List<Habitacion> buscarDisponibles(int idHotel, LocalDate entrada, LocalDate salida)
            throws PersistenciaException;
}
