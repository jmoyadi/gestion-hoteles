-- =====================================================================
-- datos_prueba.sql
-- Datos de ejemplo para probar la aplicación y grabar el vídeo del P3
-- (DataBuilders, FP.447).
--
-- Antes hay que ejecutar gestor_hotel.sql (crea las tablas y los
-- procedimientos). Este script:
--   1. VACÍA todas las tablas y reinicia los ids en 1 (se pierde lo que hubiera).
--   2. Carga 4 hoteles, 11 habitaciones de los tres tipos y 6 clientes.
--   3. Crea 6 reservas con el procedimiento crear_reserva (y cancela una con
--      cancelar_reserva), así también se prueban los procedimientos.
--
-- Las fechas de las reservas se calculan a partir de hoy (CURDATE()), para
-- que el script sirva cualquier día:
--   - Reserva 1: en curso hoy (la habitación 101 del Hotel Sol sale ocupada hoy).
--   - Reservas 2 y 3: futuras.
--   - Reserva 4: ya terminada. Se crea CONFIRMADA y la aplicación la pasa a
--     FINALIZADA al arrancar (procedimiento finalizar_reservas).
--   - Reserva 5: en curso hoy, en otro hotel.
--   - Reserva 6: futura y cancelada.
-- Pablo Navarro no tiene reservas: es el cliente que se puede eliminar.
--
-- Cómo ejecutarlo: igual que gestor_hotel.sql (Workbench: abrir y ejecutar
-- entero con el rayo; consola: mysql -u <usuario> -p < datos_prueba.sql).
--
-- Script creado con ayuda de IA (Claude) en el Producto 3.
-- =====================================================================

SET NAMES utf8mb4;
USE gestor_hotel;

-- Workbench activa por defecto "safe updates", que impide un DELETE sin
-- WHERE por clave. Se desactiva solo en esta sesión mientras se vacían las tablas.
SET SQL_SAFE_UPDATES = 0;

-- ---------------------------------------------------------------------
-- 1. Vaciar las tablas (en orden inverso a las claves foráneas) y
--    reiniciar los AUTO_INCREMENT para que los ids empiecen en 1.
--    No se usa TRUNCATE porque MySQL no lo permite en tablas a las que
--    apunta una clave foránea.
-- ---------------------------------------------------------------------
DELETE FROM reserva_habitacion;
DELETE FROM reserva;
DELETE FROM habitacion_estandar;
DELETE FROM habitacion_superior;
DELETE FROM habitacion_suite;
DELETE FROM habitacion;
DELETE FROM hotel;
DELETE FROM cliente;

ALTER TABLE reserva    AUTO_INCREMENT = 1;
ALTER TABLE habitacion AUTO_INCREMENT = 1;
ALTER TABLE hotel      AUTO_INCREMENT = 1;
ALTER TABLE cliente    AUTO_INCREMENT = 1;

SET SQL_SAFE_UPDATES = 1;

-- ---------------------------------------------------------------------
-- 2. Hoteles y habitaciones.
--    Cada habitación es una fila en habitacion y otra en la tabla de su
--    tipo, con el id que acaba de generar AUTO_INCREMENT (LAST_INSERT_ID()).
--    Los ids se guardan en variables (@...) para usarlos en las reservas.
-- ---------------------------------------------------------------------
INSERT INTO hotel (nombre, ciudad) VALUES ('Hotel Sol', 'Málaga');
SET @sol = LAST_INSERT_ID();
INSERT INTO hotel (nombre, ciudad) VALUES ('Hotel Costa', 'Málaga');
SET @costa = LAST_INSERT_ID();
INSERT INTO hotel (nombre, ciudad) VALUES ('Hotel Mar', 'Valencia');
SET @mar = LAST_INSERT_ID();
INSERT INTO hotel (nombre, ciudad) VALUES ('Hotel Centro', 'Madrid');
SET @centro = LAST_INSERT_ID();

-- Hotel Sol
INSERT INTO habitacion (numero, capacidad, precio_noche, tipo, hotel_id) VALUES (101, 2, 80.00, 'ESTANDAR', @sol);
SET @sol101 = LAST_INSERT_ID();
INSERT INTO habitacion_estandar (habitacion_id, tiene_escritorio, tiene_minibar) VALUES (@sol101, 1, 0);

INSERT INTO habitacion (numero, capacidad, precio_noche, tipo, hotel_id) VALUES (102, 2, 85.00, 'ESTANDAR', @sol);
SET @sol102 = LAST_INSERT_ID();
INSERT INTO habitacion_estandar (habitacion_id, tiene_escritorio, tiene_minibar) VALUES (@sol102, 1, 1);

INSERT INTO habitacion (numero, capacidad, precio_noche, tipo, hotel_id) VALUES (201, 3, 120.00, 'SUPERIOR', @sol);
SET @sol201 = LAST_INSERT_ID();
INSERT INTO habitacion_superior (habitacion_id, tiene_zona_estar, tiene_vistas) VALUES (@sol201, 1, 1);

INSERT INTO habitacion (numero, capacidad, precio_noche, tipo, hotel_id) VALUES (301, 4, 250.00, 'SUITE', @sol);
SET @sol301 = LAST_INSERT_ID();
INSERT INTO habitacion_suite (habitacion_id, tiene_salon_independiente, numero_banos) VALUES (@sol301, 1, 2);

-- Hotel Costa (el número 101 se repite en otro hotel: está permitido)
INSERT INTO habitacion (numero, capacidad, precio_noche, tipo, hotel_id) VALUES (101, 2, 70.00, 'ESTANDAR', @costa);
SET @costa101 = LAST_INSERT_ID();
INSERT INTO habitacion_estandar (habitacion_id, tiene_escritorio, tiene_minibar) VALUES (@costa101, 0, 0);

INSERT INTO habitacion (numero, capacidad, precio_noche, tipo, hotel_id) VALUES (202, 2, 110.00, 'SUPERIOR', @costa);
SET @costa202 = LAST_INSERT_ID();
INSERT INTO habitacion_superior (habitacion_id, tiene_zona_estar, tiene_vistas) VALUES (@costa202, 0, 1);

-- Hotel Mar
INSERT INTO habitacion (numero, capacidad, precio_noche, tipo, hotel_id) VALUES (101, 1, 60.00, 'ESTANDAR', @mar);
SET @mar101 = LAST_INSERT_ID();
INSERT INTO habitacion_estandar (habitacion_id, tiene_escritorio, tiene_minibar) VALUES (@mar101, 1, 0);

INSERT INTO habitacion (numero, capacidad, precio_noche, tipo, hotel_id) VALUES (102, 3, 130.00, 'SUPERIOR', @mar);
SET @mar102 = LAST_INSERT_ID();
INSERT INTO habitacion_superior (habitacion_id, tiene_zona_estar, tiene_vistas) VALUES (@mar102, 1, 0);

INSERT INTO habitacion (numero, capacidad, precio_noche, tipo, hotel_id) VALUES (401, 5, 300.00, 'SUITE', @mar);
SET @mar401 = LAST_INSERT_ID();
INSERT INTO habitacion_suite (habitacion_id, tiene_salon_independiente, numero_banos) VALUES (@mar401, 1, 3);

-- Hotel Centro
INSERT INTO habitacion (numero, capacidad, precio_noche, tipo, hotel_id) VALUES (10, 2, 75.00, 'ESTANDAR', @centro);
SET @centro10 = LAST_INSERT_ID();
INSERT INTO habitacion_estandar (habitacion_id, tiene_escritorio, tiene_minibar) VALUES (@centro10, 1, 1);

INSERT INTO habitacion (numero, capacidad, precio_noche, tipo, hotel_id) VALUES (20, 4, 280.00, 'SUITE', @centro);
SET @centro20 = LAST_INSERT_ID();
INSERT INTO habitacion_suite (habitacion_id, tiene_salon_independiente, numero_banos) VALUES (@centro20, 0, 2);

-- ---------------------------------------------------------------------
-- 3. Clientes
-- ---------------------------------------------------------------------
INSERT INTO cliente (nombre, apellidos, email) VALUES ('Ana', 'López García', 'ana.lopez@example.com');
SET @ana = LAST_INSERT_ID();
INSERT INTO cliente (nombre, apellidos, email) VALUES ('Luis', 'Pérez Mora', 'luis.perez@example.com');
SET @luis = LAST_INSERT_ID();
INSERT INTO cliente (nombre, apellidos, email) VALUES ('Marta', 'Ruiz Sanz', 'marta.ruiz@example.com');
SET @marta = LAST_INSERT_ID();
INSERT INTO cliente (nombre, apellidos, email) VALUES ('Jorge', 'Martín Díaz', 'jorge.martin@example.com');
SET @jorge = LAST_INSERT_ID();
INSERT INTO cliente (nombre, apellidos, email) VALUES ('Lucía', 'Fernández Gil', 'lucia.fernandez@example.com');
SET @lucia = LAST_INSERT_ID();
INSERT INTO cliente (nombre, apellidos, email) VALUES ('Pablo', 'Navarro Ortega', 'pablo.navarro@example.com');

-- ---------------------------------------------------------------------
-- 4. Reservas, con el procedimiento crear_reserva.
--    El importe lo calcula la aplicación en Java (Reserva.calcularImporte);
--    aquí se calcula igual: suma de los precios por noche × número de noches.
--    Las habitaciones se pasan como array JSON con JSON_ARRAY(...).
-- ---------------------------------------------------------------------

-- Reserva 1 · Ana · Hotel Sol · en curso hoy (de ayer a pasado mañana)
SET @entrada = CURDATE() - INTERVAL 1 DAY, @salida = CURDATE() + INTERVAL 2 DAY;
SET @importe = (SELECT SUM(precio_noche) FROM habitacion WHERE id IN (@sol101))
               * DATEDIFF(@salida, @entrada);
CALL crear_reserva(@ana, @sol, @entrada, @salida, 2, @importe, JSON_ARRAY(@sol101), @r1);

-- Reserva 2 · Luis · Hotel Sol · futura, dos habitaciones (3 + 2 = 5 personas)
SET @entrada = CURDATE() + INTERVAL 10 DAY, @salida = CURDATE() + INTERVAL 13 DAY;
SET @importe = (SELECT SUM(precio_noche) FROM habitacion WHERE id IN (@sol201, @sol102))
               * DATEDIFF(@salida, @entrada);
CALL crear_reserva(@luis, @sol, @entrada, @salida, 5, @importe, JSON_ARRAY(@sol201, @sol102), @r2);

-- Reserva 3 · Marta · Hotel Mar · futura, suite
SET @entrada = CURDATE() + INTERVAL 5 DAY, @salida = CURDATE() + INTERVAL 7 DAY;
SET @importe = (SELECT SUM(precio_noche) FROM habitacion WHERE id IN (@mar401))
               * DATEDIFF(@salida, @entrada);
CALL crear_reserva(@marta, @mar, @entrada, @salida, 4, @importe, JSON_ARRAY(@mar401), @r3);

-- Reserva 4 · Jorge · Hotel Sol · ya terminada: pasará a FINALIZADA al arrancar la aplicación
SET @entrada = CURDATE() - INTERVAL 20 DAY, @salida = CURDATE() - INTERVAL 17 DAY;
SET @importe = (SELECT SUM(precio_noche) FROM habitacion WHERE id IN (@sol201))
               * DATEDIFF(@salida, @entrada);
CALL crear_reserva(@jorge, @sol, @entrada, @salida, 2, @importe, JSON_ARRAY(@sol201), @r4);

-- Reserva 5 · Lucía · Hotel Centro · en curso hoy (de hace 3 días a mañana)
SET @entrada = CURDATE() - INTERVAL 3 DAY, @salida = CURDATE() + INTERVAL 1 DAY;
SET @importe = (SELECT SUM(precio_noche) FROM habitacion WHERE id IN (@centro20))
               * DATEDIFF(@salida, @entrada);
CALL crear_reserva(@lucia, @centro, @entrada, @salida, 3, @importe, JSON_ARRAY(@centro20), @r5);

-- Reserva 6 · Ana · Hotel Mar · futura y cancelada (con cancelar_reserva)
SET @entrada = CURDATE() + INTERVAL 30 DAY, @salida = CURDATE() + INTERVAL 32 DAY;
SET @importe = (SELECT SUM(precio_noche) FROM habitacion WHERE id IN (@mar101))
               * DATEDIFF(@salida, @entrada);
CALL crear_reserva(@ana, @mar, @entrada, @salida, 1, @importe, JSON_ARRAY(@mar101), @r6);
CALL cancelar_reserva(@r6);

-- ---------------------------------------------------------------------
-- 5. Resumen de lo cargado
-- ---------------------------------------------------------------------
SELECT (SELECT COUNT(*) FROM hotel)      AS hoteles,
       (SELECT COUNT(*) FROM habitacion) AS habitaciones,
       (SELECT COUNT(*) FROM cliente)    AS clientes,
       (SELECT COUNT(*) FROM reserva)    AS reservas;
