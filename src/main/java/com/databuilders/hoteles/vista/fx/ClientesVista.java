package com.databuilders.hoteles.vista.fx;

import com.databuilders.hoteles.controlador.ClienteController;
import com.databuilders.hoteles.controlador.FilaCliente;
import com.databuilders.hoteles.controlador.MenuController;
import com.databuilders.hoteles.excepciones.GestionHotelesException;
import javafx.beans.property.SimpleObjectProperty;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.ListView;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;

import java.util.List;

/**
 * Clase de vista de clientes.fxml (pestaña Clientes): el equivalente gráfico
 * de ClienteView en la consola.
 *
 * Solo hace trabajo de vista: lee los campos, llama a ClienteController y
 * muestra el resultado o el error. Las reglas (email válido y no repetido, no
 * eliminar un cliente con reservas) siguen en el modelo, igual que con la
 * consola.
 *
 * Opciones del menú de clientes de la consola y dónde están ahora:
 * 1 Listar → tabla y botón «Ver todos» · 2 Buscar → campo de búsqueda ·
 * 3 Añadir → «Nuevo» + «Guardar» · 4 Modificar → seleccionar + «Guardar» ·
 * 5 Eliminar → «Eliminar» (con confirmación) · 6 Reservas → lista inferior.
 *
 * Creada con ayuda de IA (Claude) en el Producto 5.
 */
public class ClientesVista {

    private final ClienteController clientes;

    /** Id del cliente que se está editando; null si el formulario es para uno nuevo. */
    private Integer idSeleccionado;

    // Componentes de clientes.fxml (fx:id)
    @FXML private TextField campoBuscar;
    @FXML private TableView<FilaCliente> tablaClientes;
    @FXML private TableColumn<FilaCliente, Integer> columnaId;
    @FXML private TableColumn<FilaCliente, String> columnaNombre;
    @FXML private TableColumn<FilaCliente, String> columnaApellidos;
    @FXML private TableColumn<FilaCliente, String> columnaEmail;
    @FXML private TableColumn<FilaCliente, Integer> columnaReservas;
    @FXML private ListView<String> listaReservas;
    @FXML private Label etiquetaFormulario;
    @FXML private TextField campoNombre;
    @FXML private TextField campoApellidos;
    @FXML private TextField campoEmail;
    @FXML private Button botonEliminar;

    public ClientesVista(MenuController controlador) {
        this.clientes = controlador.getClienteController();
    }

    /** JavaFX lo llama después de crear los componentes del FXML. */
    @FXML
    private void initialize() {
        // Cada columna toma su valor de un campo del record. Se usan lambdas
        // porque PropertyValueFactory busca getters getNombre() que un record
        // no tiene (sus métodos se llaman nombre(), id()...).
        columnaId.setCellValueFactory(celda -> new SimpleObjectProperty<>(celda.getValue().id()));
        columnaNombre.setCellValueFactory(celda -> new SimpleStringProperty(celda.getValue().nombre()));
        columnaApellidos.setCellValueFactory(celda -> new SimpleStringProperty(celda.getValue().apellidos()));
        columnaEmail.setCellValueFactory(celda -> new SimpleStringProperty(celda.getValue().email()));
        columnaReservas.setCellValueFactory(celda -> new SimpleObjectProperty<>(celda.getValue().reservas()));

        // Evento de selección: al elegir una fila se rellena el formulario
        tablaClientes.getSelectionModel().selectedItemProperty()
                .addListener((propiedad, anterior, fila) -> mostrar(fila));

        verTodos();
    }

    // ---------- Acciones de los botones (onAction en el FXML) ----------

    @FXML
    private void verTodos() {
        campoBuscar.clear();
        try {
            cargar(clientes.filasClientes());
        } catch (GestionHotelesException e) {
            Dialogos.mostrarError(e);
        }
    }

    /** Botón «Buscar» o Intro en el campo de búsqueda. */
    @FXML
    private void buscar() {
        String texto = campoBuscar.getText();
        if (texto == null || texto.isBlank()) {
            verTodos();
            return;
        }
        try {
            cargar(clientes.filasClientesPorNombre(texto));
        } catch (GestionHotelesException e) {
            Dialogos.mostrarError(e);
        }
    }

    /** Deja el formulario vacío para dar de alta un cliente. */
    @FXML
    private void nuevo() {
        tablaClientes.getSelectionModel().clearSelection();
        mostrar(null);
        campoNombre.requestFocus();
    }

    /** Alta si el formulario es nuevo; modificación si hay un cliente seleccionado. */
    @FXML
    private void guardar() {
        try {
            int id;
            if (idSeleccionado == null) {
                id = clientes.altaCliente(campoNombre.getText(), campoApellidos.getText(),
                        campoEmail.getText());
                Dialogos.informar("Cliente añadido correctamente con ID " + id + ".");
            } else {
                id = idSeleccionado;
                clientes.modificarCliente(id, campoNombre.getText(), campoApellidos.getText(),
                        campoEmail.getText());
                Dialogos.informar("Cliente modificado correctamente.");
            }
            verTodos();
            seleccionar(id);
        } catch (GestionHotelesException e) {
            // Datos inválidos, email repetido...: el formulario se queda como estaba
            Dialogos.mostrarError(e);
        }
    }

    @FXML
    private void eliminar() {
        FilaCliente fila = tablaClientes.getSelectionModel().getSelectedItem();
        if (fila == null) {
            return;
        }
        if (!Dialogos.confirmar("¿Seguro que quieres eliminar al cliente "
                + fila.nombre() + " " + fila.apellidos() + "?")) {
            return;
        }
        try {
            clientes.eliminarCliente(fila.id());
            Dialogos.informar("Cliente eliminado correctamente.");
            verTodos();
        } catch (GestionHotelesException e) {
            // Por ejemplo, si tiene reservas registradas
            Dialogos.mostrarError(e);
        }
    }

    // ---------- Métodos auxiliares de la vista ----------

    private void cargar(List<FilaCliente> filas) {
        tablaClientes.setItems(FXCollections.observableArrayList(filas));
    }

    /** Muestra en el formulario y en la lista de reservas el cliente elegido (o nada). */
    private void mostrar(FilaCliente fila) {
        if (fila == null) {
            idSeleccionado = null;
            etiquetaFormulario.setText("Nuevo cliente");
            campoNombre.clear();
            campoApellidos.clear();
            campoEmail.clear();
            botonEliminar.setDisable(true);
            listaReservas.setItems(FXCollections.observableArrayList());
            return;
        }
        idSeleccionado = fila.id();
        etiquetaFormulario.setText("Cliente " + fila.id());
        campoNombre.setText(fila.nombre());
        campoApellidos.setText(fila.apellidos());
        campoEmail.setText(fila.email());
        botonEliminar.setDisable(false);
        try {
            listaReservas.setItems(FXCollections.observableArrayList(
                    clientes.consultarReservasCliente(fila.id())));
        } catch (GestionHotelesException e) {
            Dialogos.mostrarError(e);
        }
    }

    /** Vuelve a seleccionar un cliente después de recargar la tabla. */
    private void seleccionar(int id) {
        for (FilaCliente fila : tablaClientes.getItems()) {
            if (fila.id() == id) {
                tablaClientes.getSelectionModel().select(fila);
                tablaClientes.scrollTo(fila);
                return;
            }
        }
    }
}
