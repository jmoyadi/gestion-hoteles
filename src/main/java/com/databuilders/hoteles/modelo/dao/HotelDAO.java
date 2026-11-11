package com.databuilders.hoteles.modelo.dao;

import com.databuilders.hoteles.excepciones.ElementoNoEncontradoException;
import com.databuilders.hoteles.excepciones.PersistenciaException;
import com.databuilders.hoteles.modelo.Hotel;

import java.util.List;

/**
 * Operaciones de persistencia de los hoteles (patrón DAO).
 *
 * Los hoteles que devuelve no llevan cargadas sus habitaciones: las
 * habitaciones se piden a HabitacionDAO, y es Datos quien las añade al hotel
 * cuando hacen falta. Así cada DAO se ocupa de una sola tabla y el modelo
 * sigue controlando cómo se relacionan los objetos.
 *
 * Interfaz diseñada con ayuda de IA (Claude) en el Producto 3.
 */
public interface HotelDAO {

    /**
     * Guarda un hotel nuevo.
     *
     * @return el id que ha generado la base de datos
     */
    int insertar(Hotel hotel) throws PersistenciaException;

    /** @throws ElementoNoEncontradoException si no hay ningún hotel con ese id */
    Hotel buscarPorId(int id) throws ElementoNoEncontradoException, PersistenciaException;

    /** Todos los hoteles, ordenados por id (orden de alta). */
    List<Hotel> listar() throws PersistenciaException;

    /** Hoteles de una ciudad (sin distinguir mayúsculas). */
    List<Hotel> buscarPorCiudad(String ciudad) throws PersistenciaException;
}
