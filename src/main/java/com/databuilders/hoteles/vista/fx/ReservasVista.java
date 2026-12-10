package com.databuilders.hoteles.vista.fx;

import com.databuilders.hoteles.controlador.ClienteController;
import com.databuilders.hoteles.controlador.FilaCliente;
import com.databuilders.hoteles.controlador.FilaHabitacion;
import com.databuilders.hoteles.controlador.FilaHotel;
import com.databuilders.hoteles.controlador.FilaReserva;
import com.databuilders.hoteles.controlador.HabitacionController;
import com.databuilders.hoteles.controlador.HotelController;
import com.databuilders.hoteles.controlador.MenuController;
import com.databuilders.hoteles.controlador.ReservaController;
import com.databuilders.hoteles.excepciones.GestionHotelesException;
import javafx.beans.property.SimpleObjectProperty;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.DatePicker;
import javafx.scene.control.Label;
import javafx.scene.control.ListView;
import javafx.scene.control.SelectionMode;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;

/**
 * Clase de vista de reservas.fxml (pestaña Reservas): el equivalente gráfico
 * de ReservaView en la consola.
 *
 * Opciones del menú de reservas de la consola y dónde están ahora:
 * 1 Listar → criterio «Todas» · 2 Consultar por ID → campo ID y «Consultar» ·
 * 3 Crear → formulario de la derecha, eligiendo las habitaciones entre las
 * libres · 4 Cancelar → «Cancelar reserva» (con confirmación) · 5 Buscar →
 * criterio (cliente, hotel, fecha de entrada o de salida, estado) ·
 * 6 Modificar → seleccionar la reserva, cambiar fechas, personas o
 * habitaciones y «Guardar».
 *
 * Las reglas (habitaciones libres y del hotel, capacidad, solo modificar o
 * cancelar reservas confirmadas...) siguen en el modelo; la vista solo
 * muestra los mensajes.
 *
 * Creada con ayuda de IA (Claude) en el Producto 5.
 */
public class ReservasVista {

    private static final DateTimeFormatter FECHA = DateTimeFormatter.ofPattern("dd/MM/yyyy");
    private static final List<String> CRITERIOS = List.of(
            "Todas", "Cliente", "Hotel", "Fecha de entrada", "Fecha de salida", "Estado");
    private static final List<String> ESTADOS = List.of("Confirmada", "Cancelada", "Finalizada");

    private final ReservaController reservas;
    private final ClienteController clientes;
    private final HotelController hoteles;
    private final HabitacionController habitaciones;

    /** Reserva que se está modificando; null si el formulario es para una nueva. */
    private FilaReserva seleccionada;

    // Búsqueda
    @FXML private ComboBox<String> comboCriterio;
    @FXML private ComboBox<FilaCliente> comboBuscarCliente;
    @FXML private ComboBox<FilaHotel> comboBuscarHotel;
    @FXML private DatePicker fechaBuscar;
    @FXML private ComboBox<String> comboEstado;
    @FXML private TextField campoId;
    // Tabla
    @FXML private Label etiquetaTabla;
    @FXML private TableView<FilaReserva> tablaReservas;
    @FXML private TableColumn<FilaReserva, Integer> columnaId;
    @FXML private TableColumn<FilaReserva, String> columnaCliente;
    @FXML private TableColumn<FilaReserva, String> columnaHotel;
    @FXML private TableColumn<FilaReserva, String> columnaEntrada;
    @FXML private TableColumn<FilaReserva, String> columnaSalida;
    @FXML private TableColumn<FilaReserva, Long> columnaNoches;
    @FXML private TableColumn<FilaReserva, Integer> columnaPersonas;
    @FXML private TableColumn<FilaReserva, String> columnaHabitaciones;
    @FXML private TableColumn<FilaReserva, String> columnaImporte;
    @FXML private TableColumn<FilaReserva, String> columnaEstado;
    // Formulario
    @FXML private Label etiquetaFormulario;
    @FXML private ComboBox<FilaCliente> comboCliente;
    @FXML private ComboBox<FilaHotel> comboHotel;
    @FXML private DatePicker fechaEntrada;
    @FXML private DatePicker fechaSalida;
    @FXML private TextField campoPersonas;
    @FXML private ListView<FilaHabitacion> listaHabitaciones;
    @FXML private Button botonCancelar;

    public ReservasVista(MenuController controlador) {
        this.reservas = controlador.getReservaController();
        this.clientes = controlador.getClienteController();
        this.hoteles = controlador.getHotelController();
        this.habitaciones = controlador.getHabitacionController();
    }

    @FXML
    private void initialize() {
        columnaId.setCellValueFactory(c -> new SimpleObjectProperty<>(c.getValue().id()));
        columnaCliente.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().cliente()));
        columnaHotel.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().hotel()));
        columnaEntrada.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().entrada().format(FECHA)));
        columnaSalida.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().salida().format(FECHA)));
        columnaNoches.setCellValueFactory(c -> new SimpleObjectProperty<>(c.getValue().noches()));
        columnaPersonas.setCellValueFactory(c -> new SimpleObjectProperty<>(c.getValue().personas()));
        columnaHabitaciones.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().habitaciones()));
        columnaImporte.setCellValueFactory(c -> new SimpleStringProperty(
                String.format("%.2f €", c.getValue().importe())));
        columnaEstado.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().estado()));

        comboCriterio.setItems(FXCollections.observableArrayList(CRITERIOS));
        comboCriterio.setValue(CRITERIOS.get(0));
        comboEstado.setItems(FXCollections.observableArrayList(ESTADOS));
        comboEstado.setValue(ESTADOS.get(0));
        fechaBuscar.setValue(LocalDate.now());
        cambiarCriterio();

        // Se eligen varias habitaciones con Ctrl + clic
        listaHabitaciones.getSelectionModel().setSelectionMode(SelectionMode.MULTIPLE);

        // Evento de selección: al elegir una reserva se carga en el formulario
        tablaReservas.getSelectionModel().selectedItemProperty()
                .addListener((propiedad, anterior, fila) -> mostrar(fila));

        recargarListas();
        nueva();
        buscar();
    }

    // ---------- Búsqueda (opciones 1, 2 y 5 de la consola) ----------

    /** Muestra solo el campo que necesita el criterio elegido. */
    @FXML
    private void cambiarCriterio() {
        String criterio = comboCriterio.getValue();
        mostrarSolo(comboBuscarCliente, "Cliente".equals(criterio));
        mostrarSolo(comboBuscarHotel, "Hotel".equals(criterio));
        mostrarSolo(fechaBuscar, criterio.startsWith("Fecha"));
        mostrarSolo(comboEstado, "Estado".equals(criterio));
    }

    @FXML
    private void buscar() {
        String criterio = comboCriterio.getValue();
        try {
            switch (criterio) {
                case "Cliente" -> {
                    FilaCliente cliente = comboBuscarCliente.getValue();
                    if (cliente == null) {
                        Dialogos.mostrarError("Elige un cliente.");
                        return;
                    }
                    cargar("Reservas de " + cliente.nombre() + " " + cliente.apellidos(),
                            reservas.filasReservasPorCliente(cliente.id()));
                }
                case "Hotel" -> {
                    FilaHotel hotel = comboBuscarHotel.getValue();
                    if (hotel == null) {
                        Dialogos.mostrarError("Elige un hotel.");
                        return;
                    }
                    cargar("Reservas de " + hotel.nombre(), reservas.filasReservasPorHotel(hotel.id()));
                }
                case "Fecha de entrada", "Fecha de salida" -> {
                    LocalDate fecha = fechaBuscar.getValue();
                    if (fecha == null) {
                        Dialogos.mostrarError("Elige una fecha.");
                        return;
                    }
                    boolean entrada = criterio.equals("Fecha de entrada");
                    cargar("Reservas con " + (entrada ? "entrada" : "salida") + " el " + fecha.format(FECHA),
                            entrada ? reservas.filasReservasPorFechaEntrada(fecha)
                                    : reservas.filasReservasPorFechaSalida(fecha));
                }
                case "Estado" -> cargar("Reservas en estado " + comboEstado.getValue(),
                        reservas.filasReservasPorEstado(comboEstado.getValue().toLowerCase()));
                default -> cargar("Todas las reservas", reservas.filasReservas());
            }
        } catch (GestionHotelesException e) {
            Dialogos.mostrarError(e);
        }
    }

    /** Opción 2 de la consola: consultar una reserva por su ID. */
    @FXML
    private void consultarPorId() {
        try {
            int id = leerEntero(campoId, "El ID de la reserva");
            FilaReserva fila = reservas.filaReservaPorId(id);
            cargar("Reserva " + id, List.of(fila));
            tablaReservas.getSelectionModel().select(fila);
        } catch (NumberFormatException e) {
            Dialogos.mostrarError(e.getMessage());
        } catch (GestionHotelesException e) {
            Dialogos.mostrarError(e);
        }
    }

    /** Botón «Recargar listas»: clientes y hoteles añadidos en otras pestañas. */
    @FXML
    private void recargarListas() {
        try {
            List<FilaCliente> listaClientes = clientes.filasClientes();
            List<FilaHotel> listaHoteles = hoteles.filasHoteles();
            comboBuscarCliente.setItems(FXCollections.observableArrayList(listaClientes));
            comboCliente.setItems(FXCollections.observableArrayList(listaClientes));
            comboBuscarHotel.setItems(FXCollections.observableArrayList(listaHoteles));
            comboHotel.setItems(FXCollections.observableArrayList(listaHoteles));
        } catch (GestionHotelesException e) {
            Dialogos.mostrarError(e);
        }
    }

    // ---------- Formulario (opciones 3, 4 y 6 de la consola) ----------

    /** Deja el formulario vacío para crear una reserva. */
    @FXML
    private void nueva() {
        tablaReservas.getSelectionModel().clearSelection();
        mostrar(null);
    }

    /**
     * Carga en la lista las habitaciones libres del hotel en las fechas
     * elegidas. Al modificar, se añaden las de la propia reserva (no están
     * «libres» porque las ocupa ella) y quedan marcadas.
     */
    @FXML
    private void verLibres() {
        FilaHotel hotel = comboHotel.getValue();
        LocalDate entrada = fechaEntrada.getValue();
        LocalDate salida = fechaSalida.getValue();
        if (hotel == null || entrada == null || salida == null) {
            Dialogos.mostrarError("Elige el hotel y las dos fechas.");
            return;
        }
        try {
            List<FilaHabitacion> opciones = new ArrayList<>(
                    habitaciones.filasHabitacionesDisponibles(hotel.id(), entrada, salida));
            if (seleccionada != null) {
                for (FilaHabitacion propia : habitaciones.filasHabitacionesHotel(hotel.id())) {
                    if (seleccionada.idsHabitaciones().contains(propia.id())
                            && opciones.stream().noneMatch(h -> h.id() == propia.id())) {
                        opciones.add(propia);
                    }
                }
            }
            listaHabitaciones.setItems(FXCollections.observableArrayList(opciones));
            if (seleccionada != null) {
                for (FilaHabitacion habitacion : opciones) {
                    if (seleccionada.idsHabitaciones().contains(habitacion.id())) {
                        listaHabitaciones.getSelectionModel().select(habitacion);
                    }
                }
            }
            if (opciones.isEmpty()) {
                Dialogos.informar("No hay habitaciones disponibles en esas fechas.");
            }
        } catch (GestionHotelesException e) {
            Dialogos.mostrarError(e);
        }
    }

    /** Crea la reserva o, si hay una seleccionada, la modifica. */
    @FXML
    private void guardar() {
        List<Integer> ids = new ArrayList<>();
        for (FilaHabitacion habitacion : listaHabitaciones.getSelectionModel().getSelectedItems()) {
            ids.add(habitacion.id());
        }
        if (ids.isEmpty()) {
            Dialogos.mostrarError("Pulsa «Ver habitaciones libres» y elige al menos una habitación.");
            return;
        }
        try {
            int personas = leerEntero(campoPersonas, "El número de personas");
            int id;
            if (seleccionada == null) {
                FilaCliente cliente = comboCliente.getValue();
                FilaHotel hotel = comboHotel.getValue();
                if (cliente == null || hotel == null) {
                    Dialogos.mostrarError("Elige el cliente y el hotel.");
                    return;
                }
                id = reservas.altaReserva(cliente.id(), hotel.id(), fechaEntrada.getValue(),
                        fechaSalida.getValue(), personas, ids);
                Dialogos.informar("Reserva creada correctamente con ID " + id + ".");
            } else {
                id = seleccionada.id();
                reservas.modificarReserva(id, fechaEntrada.getValue(), fechaSalida.getValue(),
                        personas, ids);
                Dialogos.informar("Reserva modificada correctamente.");
            }
            buscar();
            seleccionar(id);
        } catch (NumberFormatException e) {
            Dialogos.mostrarError(e.getMessage());
        } catch (GestionHotelesException e) {
            // Habitación ocupada, capacidad insuficiente, reserva no confirmada...
            Dialogos.mostrarError(e);
        }
    }

    @FXML
    private void cancelar() {
        if (seleccionada == null) {
            return;
        }
        if (!Dialogos.confirmar("¿Seguro que quieres cancelar la reserva " + seleccionada.id()
                + " de " + seleccionada.cliente() + "?")) {
            return;
        }
        int id = seleccionada.id();
        try {
            reservas.cancelarReserva(id);
            Dialogos.informar("Reserva cancelada correctamente.");
            buscar();
            seleccionar(id);
        } catch (GestionHotelesException e) {
            // Ya cancelada o finalizada
            Dialogos.mostrarError(e);
        }
    }

    // ---------- Métodos auxiliares de la vista ----------

    private void cargar(String titulo, List<FilaReserva> filas) {
        etiquetaTabla.setText(titulo + " (" + filas.size() + ")");
        tablaReservas.setItems(FXCollections.observableArrayList(filas));
    }

    /** Pasa al formulario la reserva elegida (modificar) o lo deja vacío (nueva). */
    private void mostrar(FilaReserva fila) {
        seleccionada = fila;
        listaHabitaciones.setItems(FXCollections.observableArrayList());
        if (fila == null) {
            etiquetaFormulario.setText("Nueva reserva");
            comboCliente.setDisable(false);
            comboHotel.setDisable(false);
            comboCliente.setValue(null);
            comboHotel.setValue(null);
            fechaEntrada.setValue(LocalDate.now());
            fechaSalida.setValue(LocalDate.now().plusDays(1));
            campoPersonas.clear();
            botonCancelar.setDisable(true);
            return;
        }
        etiquetaFormulario.setText("Modificar reserva " + fila.id() + " (" + fila.estado() + ")");
        // El cliente y el hotel no se pueden cambiar (regla del modelo)
        comboCliente.setValue(clientePorId(comboCliente.getItems(), fila.idCliente()));
        comboHotel.setValue(hotelPorId(comboHotel.getItems(), fila.idHotel()));
        comboCliente.setDisable(true);
        comboHotel.setDisable(true);
        fechaEntrada.setValue(fila.entrada());
        fechaSalida.setValue(fila.salida());
        campoPersonas.setText(String.valueOf(fila.personas()));
        botonCancelar.setDisable(false);
        verLibres();
    }

    private void seleccionar(int id) {
        for (FilaReserva fila : tablaReservas.getItems()) {
            if (fila.id() == id) {
                tablaReservas.getSelectionModel().select(fila);
                tablaReservas.scrollTo(fila);
                return;
            }
        }
    }

    private static FilaCliente clientePorId(List<FilaCliente> filas, int id) {
        return filas.stream().filter(f -> f.id() == id).findFirst().orElse(null);
    }

    private static FilaHotel hotelPorId(List<FilaHotel> filas, int id) {
        return filas.stream().filter(f -> f.id() == id).findFirst().orElse(null);
    }

    private static void mostrarSolo(javafx.scene.Node componente, boolean visible) {
        componente.setVisible(visible);
        componente.setManaged(visible);
    }

    private static int leerEntero(TextField campo, String nombre) {
        try {
            return Integer.parseInt(campo.getText().trim());
        } catch (NumberFormatException e) {
            throw new NumberFormatException(nombre + " debe ser un número entero.");
        }
    }
}
