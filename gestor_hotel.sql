-- =====================================================================
-- gestor_hotel.sql
-- Base de datos de la aplicación de gestión de hoteles (DataBuilders, FP.447 P3)
--
-- Crea desde cero la base de datos gestor_hotel: 8 tablas y 3 procedimientos
-- almacenados. Se puede ejecutar varias veces: borra lo que crea y lo vuelve
-- a crear, sin tocar nada más del servidor.
--
-- Requisitos: MySQL 8.0 o posterior (JSON_TABLE, restricciones CHECK y la
-- ordenación utf8mb4_0900_ai_ci no existen en versiones anteriores).
--
-- Cómo ejecutarlo:
--   - MySQL Workbench: File > Open SQL Script y ejecutar todo (rayo).
--   - Consola: mysql -u <usuario> -p < gestor_hotel.sql
--
-- Códigos de error propios (MYSQL_ERRNO) que lanzan los procedimientos con
-- SIGNAL. Java los lee con SQLException.getErrorCode() y los traduce a las
-- excepciones del proyecto:
--   50001  datos no válidos               -> DatosInvalidosException
--   50002  elemento no encontrado         -> ElementoNoEncontradoException
--   50003  habitación ocupada             -> HabitacionNoDisponibleException
--   50004  operación no permitida         -> OperacionNoPermitidaException
--
-- Script reescrito a partir del volcado de Workbench con ayuda de IA (Claude).
-- =====================================================================

SET NAMES utf8mb4;

CREATE DATABASE IF NOT EXISTS gestor_hotel
    DEFAULT CHARACTER SET utf8mb4
    DEFAULT COLLATE utf8mb4_0900_ai_ci;

USE gestor_hotel;

-- ---------------------------------------------------------------------
-- Borrado previo, en orden inverso a las dependencias: primero las tablas
-- que tienen claves foráneas hacia otras. Así no hace falta desactivar la
-- comprobación de claves foráneas.
-- ---------------------------------------------------------------------
DROP PROCEDURE IF EXISTS crear_reserva;
DROP PROCEDURE IF EXISTS cancelar_reserva;
DROP PROCEDURE IF EXISTS finalizar_reservas;

DROP TABLE IF EXISTS reserva_habitacion;
DROP TABLE IF EXISTS reserva;
DROP TABLE IF EXISTS habitacion_estandar;
DROP TABLE IF EXISTS habitacion_superior;
DROP TABLE IF EXISTS habitacion_suite;
DROP TABLE IF EXISTS habitacion;
DROP TABLE IF EXISTS hotel;
DROP TABLE IF EXISTS cliente;

-- ---------------------------------------------------------------------
-- cliente (clase Cliente)
-- El id lo genera MySQL (AUTO_INCREMENT): la aplicación ya no lo pide.
-- El email es único: dos clientes no pueden compartirlo. Si se intenta,
-- MySQL da el error 1062, que el DAO traduce a ElementoDuplicadoException.
-- ---------------------------------------------------------------------
CREATE TABLE cliente (
    id         INT          NOT NULL AUTO_INCREMENT,
    nombre     VARCHAR(100) NOT NULL,
    apellidos  VARCHAR(150) NOT NULL,
    email      VARCHAR(150) NOT NULL,
    PRIMARY KEY (id),
    UNIQUE KEY uq_cliente_email (email)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

-- ---------------------------------------------------------------------
-- hotel (clase Hotel)
-- ---------------------------------------------------------------------
CREATE TABLE hotel (
    id      INT          NOT NULL AUTO_INCREMENT,
    nombre  VARCHAR(150) NOT NULL,
    ciudad  VARCHAR(100) NOT NULL,
    PRIMARY KEY (id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

-- ---------------------------------------------------------------------
-- habitacion (clase abstracta Habitacion)
-- Herencia con una tabla por clase: aquí van los atributos comunes y cada
-- subclase (Estandar, Superior, Suite) tiene su propia tabla con los suyos.
-- La columna tipo indica en qué subtabla están los datos de la habitación,
-- para saber qué objeto crear al leerla sin consultar las tres subtablas.
--
-- - El número de puerta solo es único dentro de su hotel (uq_habitacion_hotel_numero).
-- - RESTRICT en hotel_id: no se puede borrar un hotel que tenga habitaciones.
-- - DECIMAL para el precio: los importes no deben guardarse en coma flotante.
-- ---------------------------------------------------------------------
CREATE TABLE habitacion (
    id            INT           NOT NULL AUTO_INCREMENT,
    numero        INT           NOT NULL,
    capacidad     INT           NOT NULL,
    precio_noche  DECIMAL(10,2) NOT NULL,
    tipo          ENUM('ESTANDAR','SUPERIOR','SUITE') NOT NULL,
    hotel_id      INT           NOT NULL,
    PRIMARY KEY (id),
    UNIQUE KEY uq_habitacion_hotel_numero (hotel_id, numero),
    CONSTRAINT fk_habitacion_hotel FOREIGN KEY (hotel_id) REFERENCES hotel (id)
        ON DELETE RESTRICT ON UPDATE CASCADE,
    CONSTRAINT chk_habitacion_capacidad CHECK (capacidad > 0),
    CONSTRAINT chk_habitacion_precio CHECK (precio_noche >= 0)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

-- ---------------------------------------------------------------------
-- Subtablas de la herencia (clases Estandar, Superior y Suite)
-- Su clave primaria es a la vez clave foránea hacia habitacion: cada fila
-- completa una única habitación. CASCADE: si se borra la habitación, se
-- borra también su parte específica.
-- ---------------------------------------------------------------------
CREATE TABLE habitacion_estandar (
    habitacion_id     INT        NOT NULL,
    tiene_escritorio  TINYINT(1) NOT NULL,
    tiene_minibar     TINYINT(1) NOT NULL,
    PRIMARY KEY (habitacion_id),
    CONSTRAINT fk_estandar_habitacion FOREIGN KEY (habitacion_id) REFERENCES habitacion (id)
        ON DELETE CASCADE ON UPDATE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE habitacion_superior (
    habitacion_id     INT        NOT NULL,
    tiene_zona_estar  TINYINT(1) NOT NULL,
    tiene_vistas      TINYINT(1) NOT NULL,
    PRIMARY KEY (habitacion_id),
    CONSTRAINT fk_superior_habitacion FOREIGN KEY (habitacion_id) REFERENCES habitacion (id)
        ON DELETE CASCADE ON UPDATE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE habitacion_suite (
    habitacion_id              INT        NOT NULL,
    tiene_salon_independiente  TINYINT(1) NOT NULL,
    numero_banos               INT        NOT NULL,
    PRIMARY KEY (habitacion_id),
    CONSTRAINT fk_suite_habitacion FOREIGN KEY (habitacion_id) REFERENCES habitacion (id)
        ON DELETE CASCADE ON UPDATE CASCADE,
    CONSTRAINT chk_suite_numero_banos CHECK (numero_banos > 0)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

-- ---------------------------------------------------------------------
-- reserva (clase Reserva)
-- - RESTRICT en cliente_id y hotel_id: no se puede borrar un cliente ni un
--   hotel con reservas (la misma regla que comprueba Datos.eliminarCliente).
-- - Los CHECK repiten las reglas de Reserva: salida posterior a la entrada,
--   importe no negativo y al menos una persona.
-- - Índices por fechas, cliente y hotel: son los campos por los que se
--   buscan reservas en la aplicación.
-- ---------------------------------------------------------------------
CREATE TABLE reserva (
    id             INT           NOT NULL AUTO_INCREMENT,
    fecha_entrada  DATE          NOT NULL,
    fecha_salida   DATE          NOT NULL,
    num_personas   INT           NOT NULL,
    importe        DECIMAL(10,2) NOT NULL DEFAULT 0.00,
    estado         ENUM('CONFIRMADA','CANCELADA','FINALIZADA') NOT NULL DEFAULT 'CONFIRMADA',
    cliente_id     INT           NOT NULL,
    hotel_id       INT           NOT NULL,
    PRIMARY KEY (id),
    KEY idx_reserva_fechas (fecha_entrada, fecha_salida),
    KEY idx_reserva_cliente (cliente_id),
    KEY idx_reserva_hotel (hotel_id),
    CONSTRAINT fk_reserva_cliente FOREIGN KEY (cliente_id) REFERENCES cliente (id)
        ON DELETE RESTRICT ON UPDATE CASCADE,
    CONSTRAINT fk_reserva_hotel FOREIGN KEY (hotel_id) REFERENCES hotel (id)
        ON DELETE RESTRICT ON UPDATE CASCADE,
    CONSTRAINT chk_reserva_fechas CHECK (fecha_salida > fecha_entrada),
    CONSTRAINT chk_reserva_importe CHECK (importe >= 0),
    CONSTRAINT chk_reserva_personas CHECK (num_personas > 0)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

-- ---------------------------------------------------------------------
-- reserva_habitacion (relación N:M entre Reserva y Habitacion)
-- Clave primaria compuesta: una habitación no puede aparecer dos veces en
-- la misma reserva.
-- - CASCADE en reserva_id: si se borra la reserva, se borran sus líneas.
-- - RESTRICT en habitacion_id: no se puede borrar una habitación reservada.
-- ---------------------------------------------------------------------
CREATE TABLE reserva_habitacion (
    reserva_id     INT NOT NULL,
    habitacion_id  INT NOT NULL,
    PRIMARY KEY (reserva_id, habitacion_id),
    KEY idx_rh_habitacion (habitacion_id),
    CONSTRAINT fk_rh_reserva FOREIGN KEY (reserva_id) REFERENCES reserva (id)
        ON DELETE CASCADE ON UPDATE CASCADE,
    CONSTRAINT fk_rh_habitacion FOREIGN KEY (habitacion_id) REFERENCES habitacion (id)
        ON DELETE RESTRICT ON UPDATE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

-- =====================================================================
-- Procedimientos almacenados
-- DELIMITER cambia el fin de instrucción a $$ para que los ; de dentro del
-- procedimiento no lo corten (lo entienden Workbench y la consola mysql).
-- =====================================================================
DELIMITER $$

-- ---------------------------------------------------------------------
-- crear_reserva
-- Crea una reserva con todas sus habitaciones en una única transacción:
-- o se guarda todo o no se guarda nada.
--
-- Parámetros:
--   p_habitaciones  ids de las habitaciones como array JSON, p. ej. '[3,7]'.
--                   Un procedimiento de MySQL no puede recibir una lista, y
--                   JSON_TABLE permite recorrer el array como si fuera una tabla.
--   p_importe       lo calcula Java (Reserva.calcularImporte) y se guarda tal cual.
--   p_id_reserva    (OUT) id que MySQL ha generado para la reserva.
--
-- Comprueba las mismas reglas que Reserva y Datos antes de insertar. Java
-- ya las ha comprobado, pero la base de datos es la única que ve todas las
-- reservas en el momento de guardar: si dos usuarios reservan la misma
-- habitación a la vez, el bloqueo FOR UPDATE hace que el segundo espere y
-- encuentre la habitación ocupada.
-- ---------------------------------------------------------------------
CREATE PROCEDURE crear_reserva(
    IN  p_cliente_id    INT,
    IN  p_hotel_id      INT,
    IN  p_fecha_entrada DATE,
    IN  p_fecha_salida  DATE,
    IN  p_num_personas  INT,
    IN  p_importe       DECIMAL(10,2),
    IN  p_habitaciones  JSON,
    OUT p_id_reserva    INT
)
BEGIN
    DECLARE v_total      INT;
    DECLARE v_distintas  INT;
    DECLARE v_del_hotel  INT;
    DECLARE v_capacidad  INT;
    DECLARE v_ocupada    INT;
    DECLARE v_mensaje    VARCHAR(200);

    -- Ante cualquier error (también los SIGNAL de abajo) se deshace todo
    -- lo hecho en la transacción y el error se pasa a Java con RESIGNAL.
    DECLARE EXIT HANDLER FOR SQLEXCEPTION
    BEGIN
        ROLLBACK;
        RESIGNAL;
    END;

    SET p_id_reserva = NULL;

    -- 1. Datos de la reserva
    IF p_fecha_entrada IS NULL OR p_fecha_salida IS NULL
            OR p_fecha_salida <= p_fecha_entrada THEN
        SIGNAL SQLSTATE '45000' SET MYSQL_ERRNO = 50001,
            MESSAGE_TEXT = 'La fecha de salida debe ser posterior a la entrada.';
    END IF;
    IF p_num_personas IS NULL OR p_num_personas <= 0 THEN
        SIGNAL SQLSTATE '45000' SET MYSQL_ERRNO = 50001,
            MESSAGE_TEXT = 'El número de personas debe ser positivo.';
    END IF;
    IF p_habitaciones IS NULL OR JSON_TYPE(p_habitaciones) <> 'ARRAY'
            OR JSON_LENGTH(p_habitaciones) = 0 THEN
        SIGNAL SQLSTATE '45000' SET MYSQL_ERRNO = 50001,
            MESSAGE_TEXT = 'La reserva debe incluir al menos una habitación.';
    END IF;

    -- 2. Cliente y hotel registrados
    IF NOT EXISTS (SELECT 1 FROM cliente WHERE id = p_cliente_id) THEN
        SIGNAL SQLSTATE '45000' SET MYSQL_ERRNO = 50002,
            MESSAGE_TEXT = 'El cliente de la reserva no está registrado.';
    END IF;
    IF NOT EXISTS (SELECT 1 FROM hotel WHERE id = p_hotel_id) THEN
        SIGNAL SQLSTATE '45000' SET MYSQL_ERRNO = 50002,
            MESSAGE_TEXT = 'El hotel de la reserva no está registrado.';
    END IF;

    START TRANSACTION;

    -- 3. Habitaciones: sin repetir, todas del hotel y con capacidad suficiente.
    --    FOR UPDATE bloquea esas habitaciones hasta el COMMIT o el ROLLBACK.
    SELECT COUNT(*), COUNT(DISTINCT j.id)
      INTO v_total, v_distintas
      FROM JSON_TABLE(p_habitaciones, '$[*]' COLUMNS (id INT PATH '$')) AS j;

    IF v_total <> v_distintas THEN
        SIGNAL SQLSTATE '45000' SET MYSQL_ERRNO = 50001,
            MESSAGE_TEXT = 'La reserva incluye una habitación repetida.';
    END IF;

    SELECT COUNT(*), COALESCE(SUM(h.capacidad), 0)
      INTO v_del_hotel, v_capacidad
      FROM habitacion AS h
     WHERE h.hotel_id = p_hotel_id
       AND h.id IN (SELECT j.id
                      FROM JSON_TABLE(p_habitaciones, '$[*]' COLUMNS (id INT PATH '$')) AS j)
       FOR UPDATE;

    IF v_del_hotel <> v_total THEN
        SIGNAL SQLSTATE '45000' SET MYSQL_ERRNO = 50001,
            MESSAGE_TEXT = 'Alguna habitación no existe o no pertenece al hotel de la reserva.';
    END IF;
    IF p_num_personas > v_capacidad THEN
        SET v_mensaje = CONCAT('Las habitaciones elegidas admiten ', v_capacidad,
                               ' personas y la reserva es para ', p_num_personas, '.');
        SIGNAL SQLSTATE '45000' SET MYSQL_ERRNO = 50001, MESSAGE_TEXT = v_mensaje;
    END IF;

    -- 4. Disponibilidad: la misma condición que Habitacion.estaDisponible().
    --    Dos estancias se solapan si cada una empieza antes de que acabe la
    --    otra; las reservas canceladas no ocupan la habitación.
    SELECT MIN(h.numero)
      INTO v_ocupada
      FROM reserva_habitacion AS rh
      JOIN reserva    AS r ON r.id = rh.reserva_id
      JOIN habitacion AS h ON h.id = rh.habitacion_id
     WHERE rh.habitacion_id IN (SELECT j.id
                                  FROM JSON_TABLE(p_habitaciones, '$[*]' COLUMNS (id INT PATH '$')) AS j)
       AND r.estado <> 'CANCELADA'
       AND p_fecha_entrada < r.fecha_salida
       AND p_fecha_salida  > r.fecha_entrada;

    IF v_ocupada IS NOT NULL THEN
        SET v_mensaje = CONCAT('La habitación ', v_ocupada,
                               ' ya está reservada en esas fechas.');
        SIGNAL SQLSTATE '45000' SET MYSQL_ERRNO = 50003, MESSAGE_TEXT = v_mensaje;
    END IF;

    -- 5. Todo correcto: se inserta la reserva y sus habitaciones
    INSERT INTO reserva (fecha_entrada, fecha_salida, num_personas, importe,
                         estado, cliente_id, hotel_id)
    VALUES (p_fecha_entrada, p_fecha_salida, p_num_personas, p_importe,
            'CONFIRMADA', p_cliente_id, p_hotel_id);

    SET p_id_reserva = LAST_INSERT_ID();

    INSERT INTO reserva_habitacion (reserva_id, habitacion_id)
    SELECT p_id_reserva, j.id
      FROM JSON_TABLE(p_habitaciones, '$[*]' COLUMNS (id INT PATH '$')) AS j;

    COMMIT;
END$$

-- ---------------------------------------------------------------------
-- cancelar_reserva
-- Pasa una reserva confirmada a CANCELADA, con las mismas reglas que
-- Reserva.cancelar(). No borra la fila: la reserva se conserva en el
-- historial y, al estar cancelada, deja de ocupar sus habitaciones.
-- FOR UPDATE bloquea la reserva mientras se comprueba y se cambia, para
-- que nadie la modifique entre medias.
-- ---------------------------------------------------------------------
CREATE PROCEDURE cancelar_reserva(IN p_id_reserva INT)
BEGIN
    DECLARE v_estado  VARCHAR(20);
    DECLARE v_mensaje VARCHAR(200);

    DECLARE EXIT HANDLER FOR SQLEXCEPTION
    BEGIN
        ROLLBACK;
        RESIGNAL;
    END;

    START TRANSACTION;

    SELECT estado INTO v_estado
      FROM reserva
     WHERE id = p_id_reserva
       FOR UPDATE;

    IF v_estado IS NULL THEN
        SET v_mensaje = CONCAT('No se ha encontrado una reserva con ID ', p_id_reserva, '.');
        SIGNAL SQLSTATE '45000' SET MYSQL_ERRNO = 50002, MESSAGE_TEXT = v_mensaje;
    END IF;
    IF v_estado = 'CANCELADA' THEN
        SIGNAL SQLSTATE '45000' SET MYSQL_ERRNO = 50004,
            MESSAGE_TEXT = 'La reserva ya está cancelada.';
    END IF;
    IF v_estado = 'FINALIZADA' THEN
        SIGNAL SQLSTATE '45000' SET MYSQL_ERRNO = 50004,
            MESSAGE_TEXT = 'No se puede cancelar una reserva finalizada.';
    END IF;

    UPDATE reserva SET estado = 'CANCELADA' WHERE id = p_id_reserva;

    COMMIT;
END$$

-- ---------------------------------------------------------------------
-- finalizar_reservas
-- Pasa a FINALIZADA las reservas confirmadas cuya fecha de salida ya ha
-- pasado (es anterior a hoy). La aplicación lo llama al arrancar, así el
-- estado de las reservas está al día sin que nadie tenga que hacerlo a mano.
-- El día de salida la reserva sigue CONFIRMADA: se finaliza al día siguiente.
--
-- Es una sola sentencia UPDATE, que MySQL ejecuta de forma atómica, así
-- que no hace falta una transacción explícita.
--
-- Parámetro de salida: cuántas reservas se han finalizado (ROW_COUNT()).
-- ---------------------------------------------------------------------
CREATE PROCEDURE finalizar_reservas(OUT p_finalizadas INT)
BEGIN
    UPDATE reserva
       SET estado = 'FINALIZADA'
     WHERE estado = 'CONFIRMADA'
       AND fecha_salida < CURDATE();

    SET p_finalizadas = ROW_COUNT();
END$$

DELIMITER ;
