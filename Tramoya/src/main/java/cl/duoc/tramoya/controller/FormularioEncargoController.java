package cl.duoc.tramoya.controller;

import cl.duoc.tramoya.dao.PersistenciaException;
import cl.duoc.tramoya.model.Agrupacion;
import cl.duoc.tramoya.model.Ajuste;
import cl.duoc.tramoya.model.Confeccion;
import cl.duoc.tramoya.model.EncargoVestuario;
import cl.duoc.tramoya.repository.EncargoRepository;

import javafx.collections.FXCollections;
import javafx.fxml.FXML;
import javafx.scene.control.CheckBox;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.TextField;
import javafx.stage.Stage;

import java.util.List;

public class FormularioEncargoController {

    // --- Datos comunes ---
    @FXML private Label lblTitulo;
    @FXML private ComboBox<String> cmbTipo;
    @FXML private TextField txtCodigo;
    @FXML private TextField txtDescripcion;
    @FXML private TextField txtUnidades;
    @FXML private ComboBox<String> cmbEstado;

    // --- Agrupación (C4) ---
    @FXML private ComboBox<Agrupacion> cmbAgrupacion;
    @FXML private CheckBox chkNuevaAgrupacion;
    @FXML private TextField txtCodigoAgrupacion;
    @FXML private TextField txtNombreAgrupacion;

    // --- Datos propios de Confección ---
    @FXML private ComboBox<String> cmbPrenda;
    @FXML private TextField txtMetrosTela;

    // --- Datos propios de Ajuste ---
    @FXML private ComboBox<String> cmbTipoAjuste;
    @FXML private TextField txtZonas;

    @FXML private Label lblError;

    private Stage ventana;
    private EncargoRepository repositorio;

    // null cuando el formulario está en modo registro
    private EncargoVestuario encargoOriginal;

    // Encargo guardado correctamente; null si se canceló
    private EncargoVestuario resultado;

    @FXML
    private void initialize() {
        cmbTipo.setItems(FXCollections.observableArrayList(Confeccion.TIPO, Ajuste.TIPO));
        cmbPrenda.setItems(FXCollections.observableArrayList(Confeccion.PRENDAS));
        cmbTipoAjuste.setItems(FXCollections.observableArrayList(Ajuste.TIPOS_AJUSTE));

        // RF6. Al elegir el tipo, solo se habilitan sus datos propios
        cmbTipo.valueProperty().addListener((observable, anterior, nuevo) -> actualizarCamposPorTipo());

        // RF1. Agrupación existente (lista) o nueva (código y nombre)
        chkNuevaAgrupacion.selectedProperty().addListener(
                (observable, anterior, nuevo) -> actualizarCamposAgrupacion());

        actualizarCamposPorTipo();
        actualizarCamposAgrupacion();
    }

    // Recibe lo necesario desde la vista principal.
    public void inicializar(Stage ventana, EncargoRepository repositorio, EncargoVestuario encargo) {
        this.ventana = ventana;
        this.repositorio = repositorio;

        List<Agrupacion> agrupaciones = repositorio.listarAgrupaciones();
        cmbAgrupacion.setItems(FXCollections.observableArrayList(agrupaciones));

        // Si no hay agrupaciones registradas, solo se puede crear una nueva
        if (agrupaciones.isEmpty()) {
            chkNuevaAgrupacion.setSelected(true);
            chkNuevaAgrupacion.setDisable(true);
        }

        if (encargo == null) {
            prepararRegistro();
        } else {
            cargarEncargo(encargo);
        }
    }

    public EncargoVestuario getResultado() {
        return resultado;
    }

    // C6. Un encargo nuevo siempre comienza en Registrado
    private void prepararRegistro() {
        lblTitulo.setText("Registrar encargo");
        cmbEstado.setItems(FXCollections.observableArrayList(EncargoVestuario.ESTADO_REGISTRADO));
        cmbEstado.setValue(EncargoVestuario.ESTADO_REGISTRADO);
        cmbEstado.setDisable(true);
    }

    // RF4. El formulario se abre con los datos cargados
    private void cargarEncargo(EncargoVestuario encargo) {
        encargoOriginal = encargo;
        lblTitulo.setText("Editar encargo " + encargo.getCodigo());

        cmbTipo.setValue(encargo.getTipo());
        cmbTipo.setDisable(true);                 // el tipo no cambia al editar

        txtCodigo.setText(encargo.getCodigo());
        txtCodigo.setDisable(true);               // C5 / RF4: el identificador no es editable

        txtDescripcion.setText(encargo.getDescripcion());
        txtUnidades.setText(String.valueOf(encargo.getUnidades()));

        // R1. Solo se ofrece el estado actual y el siguiente
        cmbEstado.setItems(FXCollections.observableArrayList(encargo.getEstado()));
        if (encargo.getEstadoSiguiente() != null) {
            cmbEstado.getItems().add(encargo.getEstadoSiguiente());
        }
        cmbEstado.setValue(encargo.getEstado());

        // Selecciona la agrupación actual en la lista
        for (Agrupacion agrupacion : cmbAgrupacion.getItems()) {
            if (agrupacion.getCodigo().equals(encargo.getAgrupacion().getCodigo())) {
                cmbAgrupacion.setValue(agrupacion);
            }
        }

        if (encargo instanceof Confeccion confeccion) {
            cmbPrenda.setValue(confeccion.getPrenda());
            txtMetrosTela.setText(String.valueOf(confeccion.getMetrosTela()));
        } else if (encargo instanceof Ajuste ajuste) {
            cmbTipoAjuste.setValue(ajuste.getTipoAjuste());
            txtZonas.setText(String.valueOf(ajuste.getZonas()));
        }
    }

    // --------------------------------------------------
    // HABILITAR CAMPOS
    // --------------------------------------------------

    // RF6. Solo quedan habilitados los datos propios del tipo elegido
    private void actualizarCamposPorTipo() {
        boolean esConfeccion = Confeccion.TIPO.equals(cmbTipo.getValue());
        boolean esAjuste = Ajuste.TIPO.equals(cmbTipo.getValue());

        cmbPrenda.setDisable(!esConfeccion);
        txtMetrosTela.setDisable(!esConfeccion);
        cmbTipoAjuste.setDisable(!esAjuste);
        txtZonas.setDisable(!esAjuste);

        // Se limpian los datos del tipo que no corresponde
        if (!esConfeccion) {
            cmbPrenda.setValue(null);
            txtMetrosTela.clear();
        }
        if (!esAjuste) {
            cmbTipoAjuste.setValue(null);
            txtZonas.clear();
        }
    }

    private void actualizarCamposAgrupacion() {
        boolean nueva = chkNuevaAgrupacion.isSelected();
        cmbAgrupacion.setDisable(nueva);
        txtCodigoAgrupacion.setDisable(!nueva);
        txtNombreAgrupacion.setDisable(!nueva);
    }

    // --------------------------------------------------
    // GUARDAR Y CANCELAR
    // --------------------------------------------------

    @FXML
    private void onGuardar() {
        lblError.setText("");
        try {
            EncargoVestuario encargo = crearEncargoDesdeFormulario();

            if (encargoOriginal == null) {
                repositorio.registrar(encargo);
            } else {
                repositorio.actualizar(encargo);
            }

            resultado = encargo;
            ventana.close();   // solo se cierra si se guardó bien

        } catch (IllegalArgumentException | PersistenciaException e) {
            // C7. El mensaje indica qué corregir; el formulario sigue abierto
            lblError.setText(e.getMessage());
        }
    }

    @FXML
    private void onCancelar() {
        resultado = null;
        ventana.close();
    }

    // --------------------------------------------------
    // CONSTRUCCIÓN DEL ENCARGO
    // --------------------------------------------------

    private EncargoVestuario crearEncargoDesdeFormulario() {
        String tipo = cmbTipo.getValue();
        if (tipo == null) {
            throw new IllegalArgumentException("Debe seleccionar el tipo de encargo (Confección o Ajuste).");
        }

        String codigo = txtCodigo.getText();
        String descripcion = txtDescripcion.getText();
        int unidades = leerEntero(txtUnidades, "Las unidades deben ser un número entero entre 1 y 10.");
        Agrupacion agrupacion = obtenerAgrupacion();

        if (Confeccion.TIPO.equals(tipo)) {
            String prenda = cmbPrenda.getValue();
            double metrosTela = leerDecimal(txtMetrosTela, "La tela debe ser un número entre 0,5 y 8 metros.");

            if (encargoOriginal == null) {
                return new Confeccion(codigo, descripcion, unidades, agrupacion, prenda, metrosTela);
            }
            // Al editar se conservan la fecha de registro y se usa el estado elegido (R1 lo valida el repositorio)
            return new Confeccion(codigo, descripcion, encargoOriginal.getFechaRegistro(), unidades,
                    cmbEstado.getValue(), agrupacion, prenda, metrosTela);
        }

        String tipoAjuste = cmbTipoAjuste.getValue();
        int zonas = leerEntero(txtZonas, "Las zonas intervenidas deben ser un número entero entre 1 y 4.");

        if (encargoOriginal == null) {
            return new Ajuste(codigo, descripcion, unidades, agrupacion, tipoAjuste, zonas);
        }
        return new Ajuste(codigo, descripcion, encargoOriginal.getFechaRegistro(), unidades,
                cmbEstado.getValue(), agrupacion, tipoAjuste, zonas);
    }

    // RF1. Agrupación ya registrada o registrada en este momento
    private Agrupacion obtenerAgrupacion() {
        if (chkNuevaAgrupacion.isSelected()) {
            return new Agrupacion(txtCodigoAgrupacion.getText(), txtNombreAgrupacion.getText());
        }
        Agrupacion seleccionada = cmbAgrupacion.getValue();
        if (seleccionada == null) {
            throw new IllegalArgumentException(
                    "Seleccione una agrupación de la lista o marque \"Nueva agrupación\".");
        }
        return seleccionada;
    }

    private int leerEntero(TextField campo, String mensajeError) {
        try {
            return Integer.parseInt(campo.getText().trim());
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException(mensajeError);
        }
    }

    // Acepta coma o punto decimal (2,5 o 2.5)
    private double leerDecimal(TextField campo, String mensajeError) {
        try {
            return Double.parseDouble(campo.getText().trim().replace(',', '.'));
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException(mensajeError);
        }
    }
}
