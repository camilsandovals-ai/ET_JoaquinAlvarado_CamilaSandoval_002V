package cl.duoc.tramoya.controller;

import cl.duoc.tramoya.dao.AgrupacionMySqlDAO;
import cl.duoc.tramoya.dao.EncargoMySqlDAO;
import cl.duoc.tramoya.dao.PersistenciaException;
import cl.duoc.tramoya.model.Ajuste;
import cl.duoc.tramoya.model.Confeccion;
import cl.duoc.tramoya.model.EncargoVestuario;
import cl.duoc.tramoya.repository.EncargoRepository;

import javafx.beans.property.ReadOnlyObjectWrapper;
import javafx.beans.property.ReadOnlyStringWrapper;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.collections.transformation.FilteredList;
import javafx.collections.transformation.SortedList;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonType;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.TableCell;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableRow;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.stage.Modality;
import javafx.stage.Stage;

import java.io.IOException;
import java.net.URL;
import java.text.NumberFormat;
import java.time.LocalDate;
import java.util.List;
import java.util.Locale;
import java.util.Optional;

/**
 * Controlador de la vista principal: tabla, búsqueda, filtro, indicadores y acciones.
 */
public class PrincipalController {

    private static final String VISTA_FORMULARIO = "/cl/duoc/tramoya/view/formulario-encargo.fxml";
    private static final String HOJA_ESTILOS = "/cl/duoc/tramoya/view/estilos.css";

    // I3. Opción del filtro que muestra todos los tipos
    private static final String FILTRO_TODOS = "Todos";

    // I2. Clase CSS de cada estado (definidas en estilos.css)
    private static final List<String> CLASES_ESTADO =
            List.of("fila-registrado", "fila-en-proceso", "fila-listo", "fila-cerrado");

    // --------------------------------------------------
    // CONTROLES DE LA INTERFAZ
    // --------------------------------------------------

    @FXML private TextField txtBuscar;
    @FXML private ComboBox<String> cmbFiltroTipo;

    @FXML private Label lblCantidadEncargos;
    @FXML private Label lblValorTotal;

    @FXML private TableView<EncargoVestuario> tblEncargos;
    @FXML private TableColumn<EncargoVestuario, String> colCodigo;
    @FXML private TableColumn<EncargoVestuario, String> colTipo;
    @FXML private TableColumn<EncargoVestuario, String> colAgrupacion;
    @FXML private TableColumn<EncargoVestuario, String> colDescripcion;
    @FXML private TableColumn<EncargoVestuario, LocalDate> colFecha;
    @FXML private TableColumn<EncargoVestuario, Integer> colUnidades;
    @FXML private TableColumn<EncargoVestuario, String> colEstado;
    @FXML private TableColumn<EncargoVestuario, Double> colValor;

    @FXML private Button btnRegistrar;
    @FXML private Button btnEditar;
    @FXML private Button btnAvanzarEstado;
    @FXML private Button btnEliminar;

    @FXML private Label lblMensaje;

    // --------------------------------------------------
    // REPOSITORIO Y LISTAS DE JAVAFX
    // --------------------------------------------------

    private final EncargoRepository repositorio =
            new EncargoRepository(new EncargoMySqlDAO(), new AgrupacionMySqlDAO());

    private final ObservableList<EncargoVestuario> encargos = FXCollections.observableArrayList();

    private FilteredList<EncargoVestuario> encargosFiltrados;

    private final NumberFormat formatoMoneda =
            NumberFormat.getCurrencyInstance(Locale.forLanguageTag("es-CL"));

    // false si no se pudo leer la base de datos al iniciar
    private boolean datosCargados = false;

    // --------------------------------------------------
    // INICIALIZACIÓN
    // --------------------------------------------------

    @FXML
    private void initialize() {
        configurarColumnas();
        configurarFilasPorEstado();

        // RF3 + I3: FilteredList para buscar y filtrar; SortedList para ordenar por columna
        encargosFiltrados = new FilteredList<>(encargos, encargo -> true);
        SortedList<EncargoVestuario> encargosOrdenados = new SortedList<>(encargosFiltrados);
        encargosOrdenados.comparatorProperty().bind(tblEncargos.comparatorProperty());
        tblEncargos.setItems(encargosOrdenados);

        // I3. Filtro por tipo: Todos, Confección o Ajuste
        cmbFiltroTipo.setItems(FXCollections.observableArrayList(FILTRO_TODOS, Confeccion.TIPO, Ajuste.TIPO));
        cmbFiltroTipo.setValue(FILTRO_TODOS);

        // RF3 (búsqueda en tiempo real) e I3 se combinan en el mismo filtro
        txtBuscar.textProperty().addListener((observable, anterior, nuevo) -> aplicarFiltros());
        cmbFiltroTipo.valueProperty().addListener((observable, anterior, nuevo) -> aplicarFiltros());

        // R1. Si el encargo seleccionado está Cerrado, se deshabilitan Editar y Eliminar
        tblEncargos.getSelectionModel().selectedItemProperty().addListener(
                (observable, anterior, seleccionado) -> actualizarBotones(seleccionado));

        cargarDatos();
    }

    private void configurarColumnas() {
        colCodigo.setCellValueFactory(dato -> new ReadOnlyStringWrapper(dato.getValue().getCodigo()));
        colTipo.setCellValueFactory(dato -> new ReadOnlyStringWrapper(dato.getValue().getTipo()));
        colAgrupacion.setCellValueFactory(
                dato -> new ReadOnlyStringWrapper(dato.getValue().getAgrupacion().getNombre()));
        colDescripcion.setCellValueFactory(dato -> new ReadOnlyStringWrapper(dato.getValue().getDescripcion()));
        colFecha.setCellValueFactory(dato -> new ReadOnlyObjectWrapper<>(dato.getValue().getFechaRegistro()));
        colUnidades.setCellValueFactory(dato -> new ReadOnlyObjectWrapper<>(dato.getValue().getUnidades()));
        colEstado.setCellValueFactory(dato -> new ReadOnlyStringWrapper(dato.getValue().getEstado()));

        // Valor como número (para ordenar bien) y mostrado con formato de pesos
        colValor.setCellValueFactory(dato -> new ReadOnlyObjectWrapper<>(dato.getValue().calcularValor()));
        colValor.setCellFactory(columna -> new TableCell<>() {
            @Override
            protected void updateItem(Double valor, boolean vacia) {
                super.updateItem(valor, vacia);
                if (vacia || valor == null) {
                    setText(null);
                    return;
                }
                String texto = formatoMoneda.format(valor);
                EncargoVestuario encargo = getTableRow() == null ? null : getTableRow().getItem();
                // R4. Se indica cuando el valor incluye el descuento por cantidad
                if (encargo != null && encargo.tieneDescuentoPorCantidad()) {
                    texto += " (-10%)";
                }
                setText(texto);
            }
        });
    }

    /**
     * I2. Cada fila recibe la clase CSS de su estado (colores en estilos.css).
     */
    private void configurarFilasPorEstado() {
        tblEncargos.setRowFactory(tabla -> new TableRow<>() {
            @Override
            protected void updateItem(EncargoVestuario encargo, boolean vacia) {
                super.updateItem(encargo, vacia);
                getStyleClass().removeAll(CLASES_ESTADO);   // las filas se reutilizan: se limpia primero
                if (!vacia && encargo != null) {
                    getStyleClass().add(claseSegunEstado(encargo.getEstado()));
                }
            }
        });
    }

    private String claseSegunEstado(String estado) {
        int posicion = EncargoVestuario.ESTADOS.indexOf(estado);
        return CLASES_ESTADO.get(posicion);   // mismo orden que los estados
    }

    // --------------------------------------------------
    // CARGA Y ACTUALIZACIÓN DE DATOS
    // --------------------------------------------------

    private void cargarDatos() {
        try {
            repositorio.cargar();
            datosCargados = true;
            refrescarTabla();
            mostrarMensaje(encargos.isEmpty()
                    ? "No hay encargos registrados."
                    : "Datos cargados desde la base de datos.");
        } catch (PersistenciaException e) {
            datosCargados = false;
            mostrarError("No fue posible conectar con la base de datos", e.getMessage());
            lblMensaje.setText("Sin conexión con la base de datos. Revise que MySQL esté iniciado.");
            btnRegistrar.setDisable(true);
            btnEditar.setDisable(true);
            btnAvanzarEstado.setDisable(true);
            btnEliminar.setDisable(true);
        }
    }

    private void refrescarTabla() {
        encargos.setAll(repositorio.listarEncargos());
        tblEncargos.refresh();   // vuelve a pintar valores (R4) y estilos (I2)
        actualizarIndicadores();
    }


    // Cantidad de encargos y suma de su valor calculado, siempre visibles.
    private void actualizarIndicadores() {
        lblCantidadEncargos.setText("Encargos registrados: " + repositorio.contarEncargos());
        lblValorTotal.setText("Valor total: " + formatoMoneda.format(repositorio.sumarValores()));
    }

    private void actualizarBotones(EncargoVestuario seleccionado) {
        boolean cerrado = seleccionado != null && seleccionado.estaCerrado();
        btnEditar.setDisable(!datosCargados || cerrado);
        btnAvanzarEstado.setDisable(!datosCargados || cerrado);
        btnEliminar.setDisable(!datosCargados || cerrado);
    }

    // --------------------------------------------------
    // BÚSQUEDA (RF3) Y FILTRO POR TIPO (I3)
    // --------------------------------------------------

    private void aplicarFiltros() {
        String busqueda = txtBuscar.getText() == null
                ? ""
                : txtBuscar.getText().trim().toLowerCase(Locale.ROOT);
        String tipo = cmbFiltroTipo.getValue();

        // La tabla muestra solo los encargos que cumplen ambos criterios
        encargosFiltrados.setPredicate(encargo -> coincideTipo(encargo, tipo) && coincideBusqueda(encargo, busqueda));

        mostrarMensaje("Búsqueda actualizada.");
    }

    private boolean coincideTipo(EncargoVestuario encargo, String tipo) {
        return tipo == null || FILTRO_TODOS.equals(tipo) || encargo.getTipo().equals(tipo);
    }

    // RF3. Por código del encargo o por nombre de la agrupación
    private boolean coincideBusqueda(EncargoVestuario encargo, String busqueda) {
        if (busqueda.isEmpty()) {
            return true;
        }
        return encargo.getCodigo().toLowerCase(Locale.ROOT).contains(busqueda)
                || encargo.getAgrupacion().getNombre().toLowerCase(Locale.ROOT).contains(busqueda);
    }

    // --------------------------------------------------
    // CREATE: REGISTRAR (RF1)
    // --------------------------------------------------

    @FXML
    private void onRegistrar() {
        Optional<EncargoVestuario> resultado = abrirFormulario(null);
        if (resultado.isPresent()) {
            refrescarTabla();
            mostrarMensaje("Encargo registrado: " + resultado.get().getCodigo());
        }
    }

    // --------------------------------------------------
    // UPDATE: EDITAR (RF4)
    // --------------------------------------------------

    @FXML
    private void onEditar() {
        EncargoVestuario seleccionado = tblEncargos.getSelectionModel().getSelectedItem();
        if (seleccionado == null) {
            mostrarAviso("Debe seleccionar un encargo para editar.");
            return;
        }
        // R1. Un encargo Cerrado no puede editarse
        if (seleccionado.estaCerrado()) {
            mostrarAviso("El encargo " + seleccionado.getCodigo() + " está Cerrado y no puede editarse.");
            return;
        }

        Optional<EncargoVestuario> resultado = abrirFormulario(seleccionado);
        if (resultado.isPresent()) {
            refrescarTabla();
            mostrarMensaje("Encargo actualizado: " + resultado.get().getCodigo());
        }
    }

    // --------------------------------------------------
    // CAMBIO DE ESTADO (C6 / R1)
    // --------------------------------------------------

    @FXML
    private void onAvanzarEstado() {
        EncargoVestuario seleccionado = tblEncargos.getSelectionModel().getSelectedItem();
        if (seleccionado == null) {
            mostrarAviso("Debe seleccionar un encargo para cambiar su estado.");
            return;
        }
        // R1. Un encargo Cerrado ya no cambia de estado
        String siguiente = seleccionado.getEstadoSiguiente();
        if (siguiente == null) {
            mostrarAviso("El encargo " + seleccionado.getCodigo() + " está Cerrado y no puede cambiar de estado.");
            return;
        }

        Alert confirmacion = crearAlerta(Alert.AlertType.CONFIRMATION, "Cambiar estado");
        confirmacion.setHeaderText("¿Avanzar el encargo " + seleccionado.getCodigo() + "?");
        confirmacion.setContentText(seleccionado.getEstado() + "  ->  " + siguiente
                + (EncargoVestuario.ESTADO_CERRADO.equals(siguiente)
                ? "\nUn encargo Cerrado ya no puede editarse ni eliminarse."
                : ""));

        Optional<ButtonType> respuesta = confirmacion.showAndWait();
        if (respuesta.isEmpty() || respuesta.get() != ButtonType.OK) {
            return;
        }

        try {
            String nuevoEstado = repositorio.avanzarEstado(seleccionado.getCodigo());
            refrescarTabla();
            mostrarMensaje("Encargo " + seleccionado.getCodigo() + " ahora está " + nuevoEstado + ".");
        } catch (PersistenciaException | IllegalArgumentException e) {
            mostrarError("No se pudo cambiar el estado", e.getMessage());
        }
    }

    // --------------------------------------------------
    // DELETE: ELIMINAR (RF5)
    // --------------------------------------------------

    @FXML
    private void onEliminar() {
        EncargoVestuario seleccionado = tblEncargos.getSelectionModel().getSelectedItem();
        if (seleccionado == null) {
            mostrarAviso("Debe seleccionar un encargo para eliminar.");
            return;
        }
        // R1. Un encargo Cerrado no puede eliminarse
        if (seleccionado.estaCerrado()) {
            mostrarAviso("El encargo " + seleccionado.getCodigo() + " está Cerrado y no puede eliminarse.");
            return;
        }

        // RF5. Confirmación previa
        Alert confirmacion = crearAlerta(Alert.AlertType.CONFIRMATION, "Confirmar eliminación");
        confirmacion.setHeaderText("¿Eliminar el encargo " + seleccionado.getCodigo() + "?");
        confirmacion.setContentText(seleccionado.getDescripcion() + " - "
                + seleccionado.getAgrupacion().getNombre() + "\nEsta acción no se puede deshacer.");

        Optional<ButtonType> respuesta = confirmacion.showAndWait();
        if (respuesta.isEmpty() || respuesta.get() != ButtonType.OK) {
            return;
        }

        try {
            repositorio.eliminar(seleccionado.getCodigo());
            refrescarTabla();
            mostrarMensaje("Encargo eliminado: " + seleccionado.getCodigo());
        } catch (PersistenciaException | IllegalArgumentException e) {
            mostrarError("No se pudo eliminar el encargo", e.getMessage());
        }
    }

    // --------------------------------------------------
    // VISTA SECUNDARIA: FORMULARIO MODAL
    // --------------------------------------------------

    private Optional<EncargoVestuario> abrirFormulario(EncargoVestuario encargoActual) {
        try {
            URL rutaFxml = getClass().getResource(VISTA_FORMULARIO);
            if (rutaFxml == null) {
                throw new IOException("No se encontró la vista " + VISTA_FORMULARIO);
            }

            FXMLLoader cargador = new FXMLLoader(rutaFxml);
            Parent raiz = cargador.load();
            FormularioEncargoController controlador = cargador.getController();

            Stage ventana = new Stage();
            ventana.setTitle(encargoActual == null ? "Registrar encargo" : "Editar encargo");
            ventana.initOwner(tblEncargos.getScene().getWindow());
            ventana.initModality(Modality.WINDOW_MODAL);
            ventana.setScene(new Scene(raiz));
            ventana.setResizable(false);

            controlador.inicializar(ventana, repositorio, encargoActual);

            ventana.showAndWait();

            return Optional.ofNullable(controlador.getResultado());

        } catch (IOException e) {
            mostrarError("No se pudo abrir el formulario", e.getMessage());
            return Optional.empty();
        }
    }

    // --------------------------------------------------
    // MENSAJES AL USUARIO
    // --------------------------------------------------

    private void mostrarMensaje(String mensaje) {
        lblMensaje.setText(mensaje + " | Mostrando " + encargosFiltrados.size()
                + " de " + encargos.size() + " encargos.");
    }

    private void mostrarAviso(String mensaje) {
        Alert alerta = crearAlerta(Alert.AlertType.INFORMATION, "Atención");
        alerta.setHeaderText(null);
        alerta.setContentText(mensaje);
        alerta.showAndWait();
    }

    private void mostrarError(String titulo, String mensaje) {
        Alert alerta = crearAlerta(Alert.AlertType.ERROR, titulo);
        alerta.setHeaderText(titulo);
        alerta.setContentText(mensaje);
        alerta.showAndWait();
    }

    // RF7. Los cuadros de diálogo también usan la hoja de estilos de la aplicación
    private Alert crearAlerta(Alert.AlertType tipo, String titulo) {
        Alert alerta = new Alert(tipo);
        alerta.setTitle(titulo);
        URL hoja = getClass().getResource(HOJA_ESTILOS);
        if (hoja != null) {
            alerta.getDialogPane().getStylesheets().add(hoja.toExternalForm());
        }
        return alerta;
    }
}
