package com.databuilders.hoteles.vista.fx;

import com.databuilders.hoteles.controlador.FilaHotel;
import com.databuilders.hoteles.controlador.HabitacionController;
import com.databuilders.hoteles.controlador.HotelController;
import com.databuilders.hoteles.controlador.MenuController;
import com.databuilders.hoteles.excepciones.GestionHotelesException;
import javafx.beans.property.SimpleObjectProperty;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.fxml.FXML;
import javafx.scene.control.ComboBox;
import javafx.scene.control.DatePicker;
import javafx.scene.control.Label;
import javafx.scene.control.ListView;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;

import java.time.LocalDate;
import java.util.List;

/**
 * Clase de vista de hoteles.fxml (pestaña Hoteles): el equivalente gráfico
 * de HotelView en la consola.
 *
 * Opciones del menú de hoteles de la consola y dónde están ahora:
 * 1 Mostrar → tabla y «Ver todos» · 2 Añadir → formulario de la derecha ·
 * 3 Buscar por ciudad → campo de búsqueda · 4 Disponibles hoy, 5 Por
 * categoría y 6 Número de disponibles → consultas del hotel seleccionado,
 * con el resultado en la lista inferior.
 *
 * Usa HotelController y, para listar las habitaciones del hotel elegido,
 * HabitacionController (los dos los da el MenuController).
 *
 * Creada con ayuda de IA (Claude) en el Producto 5.
 */
public class HotelesVista {

    /** Categorías tal como se muestran; el controlador recibe el valor sin tilde. */
    private static final List<String> CATEGORIAS = List.of("Estándar", "Superior", "Suite");

    private final HotelController hoteles;
    private final HabitacionController habitaciones;

    @FXML private TextField campoCiudad;
    @FXML private TableView<FilaHotel> tablaHoteles;
    @FXML private TableColumn<FilaHotel, Integer> columnaId;
    @FXML private TableColumn<FilaHotel, String> columnaNombre;
    @FXML private TableColumn<FilaHotel, String> columnaCiudad;
    @FXML private TableColumn<FilaHotel, Integer> columnaHabitaciones;
    @FXML private Label etiquetaResultado;
    @FXML private ListView<String> listaResultado;
    @FXML private ComboBox<String> comboCategoria;
    @FXML private DatePicker fechaEntrada;
    @FXML private DatePicker fechaSalida;
    @FXML private TextField campoNombre;
    @FXML private TextField campoNuevaCiudad;

    public HotelesVista(MenuController controlador) {
        this.hoteles = controlador.getHotelController();
        this.habitaciones = controlador.getHabitacionController();
    }

    @FXML
    private void initialize() {
        columnaId.setCellValueFactory(celda -> new SimpleObjectProperty<>(celda.getValue().id()));
        columnaNombre.setCellValueFactory(celda -> new SimpleStringProperty(celda.getValue().nombre()));
        columnaCiudad.setCellValueFactory(celda -> new SimpleStringProperty(celda.getValue().ciudad()));
        columnaHabitaciones.setCellValueFactory(celda -> new SimpleObjectProperty<>(celda.getValue().habitaciones()));

        comboCategoria.setItems(FXCollections.observableArrayList(CATEGORIAS));
        comboCategoria.setValue(CATEGORIAS.get(0));
        fechaEntrada.setValue(LocalDate.now());
        fechaSalida.setValue(LocalDate.now().plusDays(1));

        // Evento de selección: al elegir un hotel se listan sus habitaciones
        tablaHoteles.getSelectionModel().selectedItemProperty()
                .addListener((propiedad, anterior, fila) -> mostrarHabitaciones(fila));

        verTodos();
    }

    // ---------- Listado y búsqueda ----------

    @FXML
    private void verTodos() {
        campoCiudad.clear();
        try {
            cargar(hoteles.filasHoteles());
        } catch (GestionHotelesException e) {
            Dialogos.mostrarError(e);
        }
    }

    @FXML
    private void buscar() {
        String ciudad = campoCiudad.getText();
        if (ciudad == null || ciudad.isBlank()) {
            verTodos();
            return;
        }
        try {
            cargar(hoteles.filasHotelesPorCiudad(ciudad));
        } catch (GestionHotelesException e) {
            Dialogos.mostrarError(e);
        }
    }

    // ---------- Alta ----------

    @FXML
    private void anadir() {
        try {
            int id = hoteles.altaHotel(campoNombre.getText(), campoNuevaCiudad.getText());
            Dialogos.informar("Hotel añadido correctamente con ID " + id + ".");
            campoNombre.clear();
            campoNuevaCiudad.clear();
            verTodos();
            seleccionar(id);
        } catch (GestionHotelesException e) {
            Dialogos.mostrarError(e);
        }
    }

    // ---------- Consultas del hotel seleccionado ----------

    @FXML
    private void disponiblesHoy() {
        FilaHotel hotel = hotelElegido();
        if (hotel == null) {
            return;
        }
        try {
            mostrarResultado("Habitaciones libres hoy en " + hotel.nombre(),
                    hoteles.habitacionesDisponiblesHoy(hotel.id()));
        } catch (GestionHotelesException e) {
            Dialogos.mostrarError(e);
        }
    }

    @FXML
    private void porCategoria() {
        FilaHotel hotel = hotelElegido();
        if (hotel == null) {
            return;
        }
        String categoria = comboCategoria.getValue();
        try {
            mostrarResultado("Habitaciones " + categoria + " de " + hotel.nombre(),
                    hoteles.habitacionesPorCategoria(hotel.id(), sinTilde(categoria)));
        } catch (GestionHotelesException e) {
            Dialogos.mostrarError(e);
        }
    }

    @FXML
    private void contarDisponibles() {
        FilaHotel hotel = hotelElegido();
        if (hotel == null) {
            return;
        }
        LocalDate entrada = fechaEntrada.getValue();
        LocalDate salida = fechaSalida.getValue();
        if (entrada == null || salida == null) {
            Dialogos.mostrarError("Elige la fecha de entrada y la de salida.");
            return;
        }
        try {
            int libres = hoteles.contarHabitacionesDisponibles(hotel.id(), entrada, salida);
            Dialogos.informar("Habitaciones disponibles en " + hotel.nombre()
                    + " del " + entrada + " al " + salida + ": " + libres);
        } catch (GestionHotelesException e) {
            // Por ejemplo, si la salida no es posterior a la entrada
            Dialogos.mostrarError(e);
        }
    }

    // ---------- Métodos auxiliares de la vista ----------

    private void cargar(List<FilaHotel> filas) {
        tablaHoteles.setItems(FXCollections.observableArrayList(filas));
    }

    /** Al seleccionar un hotel se muestran todas sus habitaciones. */
    private void mostrarHabitaciones(FilaHotel fila) {
        if (fila == null) {
            mostrarResultado("Selecciona un hotel", List.of());
            return;
        }
        try {
            mostrarResultado("Habitaciones de " + fila.nombre(),
                    habitaciones.listarHabitacionesHotel(fila.id()));
        } catch (GestionHotelesException e) {
            Dialogos.mostrarError(e);
        }
    }

    private void mostrarResultado(String titulo, List<String> lineas) {
        etiquetaResultado.setText(titulo);
        listaResultado.setItems(FXCollections.observableArrayList(lineas));
    }

    /** Hotel seleccionado en la tabla, o null (con aviso) si no hay ninguno. */
    private FilaHotel hotelElegido() {
        FilaHotel fila = tablaHoteles.getSelectionModel().getSelectedItem();
        if (fila == null) {
            Dialogos.mostrarError("Selecciona primero un hotel en la tabla.");
        }
        return fila;
    }

    private void seleccionar(int id) {
        for (FilaHotel fila : tablaHoteles.getItems()) {
            if (fila.id() == id) {
                tablaHoteles.getSelectionModel().select(fila);
                tablaHoteles.scrollTo(fila);
                return;
            }
        }
    }

    /** "Estándar" → "estandar": el valor que espera HotelController. */
    private static String sinTilde(String categoria) {
        return categoria.toLowerCase().replace('á', 'a');
    }
}
