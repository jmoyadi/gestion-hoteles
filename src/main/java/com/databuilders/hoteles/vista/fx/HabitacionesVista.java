package com.databuilders.hoteles.vista.fx;

import com.databuilders.hoteles.controlador.FilaHabitacion;
import com.databuilders.hoteles.controlador.FilaHotel;
import com.databuilders.hoteles.controlador.HabitacionController;
import com.databuilders.hoteles.controlador.HotelController;
import com.databuilders.hoteles.controlador.MenuController;
import com.databuilders.hoteles.excepciones.GestionHotelesException;
import javafx.beans.property.SimpleObjectProperty;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.fxml.FXML;
import javafx.scene.control.CheckBox;
import javafx.scene.control.ComboBox;
import javafx.scene.control.DatePicker;
import javafx.scene.control.Label;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;

import java.time.LocalDate;
import java.util.List;

/**
 * Clase de vista de habitaciones.fxml (pestaña Habitaciones): el equivalente
 * gráfico de HabitacionView en la consola.
 *
 * Opciones del menú de habitaciones de la consola y dónde están ahora:
 * 1 Añadir → formulario de la derecha, cuyos campos propios cambian con el
 * tipo · 2 Listar → elegir el hotel arriba · 3 Disponibles por fechas →
 * fechas, filtro opcional de personas y «Buscar libres».
 *
 * La vista solo comprueba el formato de lo que se escribe (que el número sea
 * un número); las reglas (capacidad positiva, número no repetido en el
 * hotel...) siguen en el modelo.
 *
 * Creada con ayuda de IA (Claude) en el Producto 5.
 */
public class HabitacionesVista {

    private static final List<String> TIPOS = List.of("Estándar", "Superior", "Suite");

    private final HabitacionController habitaciones;
    private final HotelController hoteles;

    @FXML private ComboBox<FilaHotel> comboHotel;
    @FXML private Label etiquetaTabla;
    @FXML private TableView<FilaHabitacion> tablaHabitaciones;
    @FXML private TableColumn<FilaHabitacion, Integer> columnaId;
    @FXML private TableColumn<FilaHabitacion, Integer> columnaNumero;
    @FXML private TableColumn<FilaHabitacion, String> columnaTipo;
    @FXML private TableColumn<FilaHabitacion, Integer> columnaCapacidad;
    @FXML private TableColumn<FilaHabitacion, String> columnaPrecio;
    @FXML private TableColumn<FilaHabitacion, String> columnaCaracteristicas;
    // Búsqueda de libres
    @FXML private DatePicker fechaEntrada;
    @FXML private DatePicker fechaSalida;
    @FXML private CheckBox checkPersonas;
    @FXML private TextField campoPersonas;
    // Alta
    @FXML private ComboBox<String> comboTipo;
    @FXML private TextField campoNumero;
    @FXML private TextField campoCapacidad;
    @FXML private TextField campoPrecio;
    @FXML private CheckBox checkExtra1;
    @FXML private CheckBox checkExtra2;
    @FXML private Label etiquetaBanos;
    @FXML private TextField campoBanos;

    public HabitacionesVista(MenuController controlador) {
        this.habitaciones = controlador.getHabitacionController();
        this.hoteles = controlador.getHotelController();
    }

    @FXML
    private void initialize() {
        columnaId.setCellValueFactory(celda -> new SimpleObjectProperty<>(celda.getValue().id()));
        columnaNumero.setCellValueFactory(celda -> new SimpleObjectProperty<>(celda.getValue().numero()));
        columnaTipo.setCellValueFactory(celda -> new SimpleStringProperty(celda.getValue().tipo()));
        columnaCapacidad.setCellValueFactory(celda -> new SimpleObjectProperty<>(celda.getValue().capacidad()));
        columnaPrecio.setCellValueFactory(celda -> new SimpleStringProperty(
                String.format("%.2f €", celda.getValue().precioNoche())));
        columnaCaracteristicas.setCellValueFactory(celda -> new SimpleStringProperty(
                celda.getValue().caracteristicas()));

        fechaEntrada.setValue(LocalDate.now());
        fechaSalida.setValue(LocalDate.now().plusDays(1));
        campoPersonas.setDisable(true);

        comboTipo.setItems(FXCollections.observableArrayList(TIPOS));
        comboTipo.setValue(TIPOS.get(0));
        cambiarTipo();

        recargarHoteles();
    }

    // ---------- Hotel elegido y listado ----------

    /** Botón «Recargar»: por si se ha añadido un hotel en la pestaña Hoteles. */
    @FXML
    private void recargarHoteles() {
        FilaHotel elegido = comboHotel.getValue();
        try {
            comboHotel.setItems(FXCollections.observableArrayList(hoteles.filasHoteles()));
        } catch (GestionHotelesException e) {
            Dialogos.mostrarError(e);
            return;
        }
        // Se mantiene el hotel que estaba elegido; si no había, el primero
        for (FilaHotel fila : comboHotel.getItems()) {
            if (elegido == null || fila.id() == elegido.id()) {
                comboHotel.setValue(fila);
                break;
            }
        }
        verTodas();
    }

    /** Al elegir un hotel o pulsar «Ver todas»: todas sus habitaciones. */
    @FXML
    private void verTodas() {
        FilaHotel hotel = comboHotel.getValue();
        if (hotel == null) {
            return;
        }
        try {
            mostrar("Habitaciones de " + hotel.nombre(), habitaciones.filasHabitacionesHotel(hotel.id()));
        } catch (GestionHotelesException e) {
            Dialogos.mostrarError(e);
        }
    }

    // ---------- Búsqueda de libres ----------

    @FXML
    private void cambiarFiltroPersonas() {
        campoPersonas.setDisable(!checkPersonas.isSelected());
    }

    @FXML
    private void buscarLibres() {
        FilaHotel hotel = comboHotel.getValue();
        LocalDate entrada = fechaEntrada.getValue();
        LocalDate salida = fechaSalida.getValue();
        if (hotel == null || entrada == null || salida == null) {
            Dialogos.mostrarError("Elige el hotel y las dos fechas.");
            return;
        }
        try {
            if (checkPersonas.isSelected()) {
                int personas = leerEntero(campoPersonas, "El número de personas");
                mostrar("Habitaciones libres para " + personas + " persona(s) en " + hotel.nombre(),
                        habitaciones.filasHabitacionesDisponibles(hotel.id(), entrada, salida, personas));
            } else {
                mostrar("Habitaciones libres en " + hotel.nombre() + " del " + entrada + " al " + salida,
                        habitaciones.filasHabitacionesDisponibles(hotel.id(), entrada, salida));
            }
        } catch (NumberFormatException e) {
            Dialogos.mostrarError(e.getMessage());
        } catch (GestionHotelesException e) {
            Dialogos.mostrarError(e);
        }
    }

    // ---------- Alta ----------

    /** Al cambiar el tipo, los campos propios cambian (como las preguntas de la consola). */
    @FXML
    private void cambiarTipo() {
        String tipo = comboTipo.getValue();
        boolean suite = "Suite".equals(tipo);
        switch (tipo) {
            case "Superior" -> {
                checkExtra1.setText("Tiene zona de estar");
                checkExtra2.setText("Tiene vistas");
            }
            case "Suite" -> checkExtra1.setText("Tiene salón independiente");
            default -> {
                checkExtra1.setText("Tiene escritorio");
                checkExtra2.setText("Tiene minibar");
            }
        }
        // En la suite, el segundo dato es el número de baños en lugar de una casilla
        checkExtra2.setVisible(!suite);
        checkExtra2.setManaged(!suite);
        etiquetaBanos.setVisible(suite);
        etiquetaBanos.setManaged(suite);
        campoBanos.setVisible(suite);
        campoBanos.setManaged(suite);
    }

    @FXML
    private void anadir() {
        FilaHotel hotel = comboHotel.getValue();
        if (hotel == null) {
            Dialogos.mostrarError("Elige primero el hotel.");
            return;
        }
        try {
            int numero = leerEntero(campoNumero, "El número de habitación");
            int capacidad = leerEntero(campoCapacidad, "La capacidad");
            double precio = leerDecimal(campoPrecio, "El precio por noche");
            int id = switch (comboTipo.getValue()) {
                case "Superior" -> habitaciones.altaHabitacionSuperior(hotel.id(), numero, capacidad,
                        precio, checkExtra1.isSelected(), checkExtra2.isSelected());
                case "Suite" -> habitaciones.altaHabitacionSuite(hotel.id(), numero, capacidad,
                        precio, checkExtra1.isSelected(), leerEntero(campoBanos, "El número de baños"));
                default -> habitaciones.altaHabitacionEstandar(hotel.id(), numero, capacidad,
                        precio, checkExtra1.isSelected(), checkExtra2.isSelected());
            };
            Dialogos.informar("Habitación añadida correctamente con ID " + id + ".");
            limpiarAlta();
            verTodas();
            seleccionar(id);
        } catch (NumberFormatException e) {
            Dialogos.mostrarError(e.getMessage());
        } catch (GestionHotelesException e) {
            // Número repetido en el hotel, capacidad no válida...
            Dialogos.mostrarError(e);
        }
    }

    // ---------- Métodos auxiliares de la vista ----------

    private void mostrar(String titulo, List<FilaHabitacion> filas) {
        etiquetaTabla.setText(titulo);
        tablaHabitaciones.setItems(FXCollections.observableArrayList(filas));
    }

    private void seleccionar(int id) {
        for (FilaHabitacion fila : tablaHabitaciones.getItems()) {
            if (fila.id() == id) {
                tablaHabitaciones.getSelectionModel().select(fila);
                tablaHabitaciones.scrollTo(fila);
                return;
            }
        }
    }

    private void limpiarAlta() {
        campoNumero.clear();
        campoCapacidad.clear();
        campoPrecio.clear();
        campoBanos.clear();
        checkExtra1.setSelected(false);
        checkExtra2.setSelected(false);
    }

    /**
     * Convierte el texto de un campo en entero. Es comprobación de formato
     * (lo que hacía Consola.leerEntero), no una regla del negocio.
     */
    private static int leerEntero(TextField campo, String nombre) {
        try {
            return Integer.parseInt(campo.getText().trim());
        } catch (NumberFormatException e) {
            throw new NumberFormatException(nombre + " debe ser un número entero.");
        }
    }

    /** Admite coma o punto como separador decimal (25,50 o 25.50). */
    private static double leerDecimal(TextField campo, String nombre) {
        try {
            return Double.parseDouble(campo.getText().trim().replace(',', '.'));
        } catch (NumberFormatException e) {
            throw new NumberFormatException(nombre + " debe ser un número (por ejemplo, 85,50).");
        }
    }
}
