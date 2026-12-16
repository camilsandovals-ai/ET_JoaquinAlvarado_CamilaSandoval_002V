package cl.duoc.tramoya.model;

import java.time.LocalDate;
import java.util.List;

public abstract class EncargoVestuario implements IValorizable {

    // C5. Identificador: prefijo VES, guion y cuatro dígitos
    private static final String FORMATO_CODIGO = "VES-\\d{4}";

    // C6. Estados en el orden definido; todo encargo nuevo comienza en el primero
    public static final String ESTADO_REGISTRADO = "Registrado";
    public static final String ESTADO_EN_PROCESO = "En proceso";
    public static final String ESTADO_LISTO = "Listo";
    public static final String ESTADO_CERRADO = "Cerrado";
    public static final List<String> ESTADOS =
            List.of(ESTADO_REGISTRADO, ESTADO_EN_PROCESO, ESTADO_LISTO, ESTADO_CERRADO);

    public static final int UNIDADES_MINIMAS = 1;
    public static final int UNIDADES_MAXIMAS = 10;

    // R4. Descuento por cantidad: 10 % si la agrupación tiene 3 o más encargos
    public static final int ENCARGOS_PARA_DESCUENTO = 3;
    private static final double DESCUENTO_POR_CANTIDAD = 0.10;

    private String codigo;
    private String descripcion;
    private LocalDate fechaRegistro;
    private int unidades;
    private String estado;
    private Agrupacion agrupacion;

    protected EncargoVestuario(String codigo, String descripcion, int unidades, Agrupacion agrupacion) {
        this(codigo, descripcion, LocalDate.now(), unidades, ESTADO_REGISTRADO, agrupacion);
    }

    protected EncargoVestuario(String codigo, String descripcion, LocalDate fechaRegistro,
                               int unidades, String estado, Agrupacion agrupacion) {
        setCodigo(codigo);
        setDescripcion(descripcion);
        setFechaRegistro(fechaRegistro);
        setUnidades(unidades);
        setEstado(estado);
        setAgrupacion(agrupacion);
    }

    // ----------------------------------------------------------------------
    // Código: se valida el formato y no tiene setter público (C5: no se modifica)
    // ----------------------------------------------------------------------

    public String getCodigo() {
        return codigo;
    }

    private void setCodigo(String codigo) {
        if (codigo == null || codigo.isBlank()) {
            throw new IllegalArgumentException("El código del encargo es obligatorio.");
        }
        String codigoLimpio = codigo.trim().toUpperCase();
        if (!codigoLimpio.matches(FORMATO_CODIGO)) {
            throw new IllegalArgumentException(
                    "El código debe tener el formato VES-0000 (por ejemplo, VES-0001).");
        }
        this.codigo = codigoLimpio;
    }

    // ----------------------------------------------------------------------
    // Datos comunes
    // ----------------------------------------------------------------------

    public String getDescripcion() {
        return descripcion;
    }

    public void setDescripcion(String descripcion) {
        if (descripcion == null || descripcion.isBlank()) {
            throw new IllegalArgumentException("La descripción es obligatoria.");
        }
        if (descripcion.trim().length() > 150) {
            throw new IllegalArgumentException("La descripción no puede superar 150 caracteres.");
        }
        this.descripcion = descripcion.trim();
    }

    public LocalDate getFechaRegistro() {
        return fechaRegistro;
    }

    private void setFechaRegistro(LocalDate fechaRegistro) {
        if (fechaRegistro == null) {
            throw new IllegalArgumentException("La fecha de registro es obligatoria.");
        }
        this.fechaRegistro = fechaRegistro;
    }

    public int getUnidades() {
        return unidades;
    }

    public void setUnidades(int unidades) {
        if (unidades < UNIDADES_MINIMAS || unidades > UNIDADES_MAXIMAS) {
            throw new IllegalArgumentException(
                    "Las unidades deben estar entre " + UNIDADES_MINIMAS + " y " + UNIDADES_MAXIMAS + ".");
        }
        this.unidades = unidades;
    }

    public Agrupacion getAgrupacion() {
        return agrupacion;
    }

    public void setAgrupacion(Agrupacion agrupacion) {
        if (agrupacion == null) {
            throw new IllegalArgumentException("Debe asociar el encargo a una agrupación.");
        }
        this.agrupacion = agrupacion;
    }

    // ----------------------------------------------------------------------
    // Estado (C6) y avance de estado (R1)
    // ----------------------------------------------------------------------

    public String getEstado() {
        return estado;
    }

    private void setEstado(String estado) {
        if (estado == null || !ESTADOS.contains(estado)) {
            throw new IllegalArgumentException(
                    "El estado debe ser uno de: Registrado, En proceso, Listo o Cerrado.");
        }
        this.estado = estado;
    }

    //Avance de estado
    public String getEstadoSiguiente() {
        int posicion = ESTADOS.indexOf(estado);
        if (posicion == ESTADOS.size() - 1) {
            return null;
        }
        return ESTADOS.get(posicion + 1);
    }

    public void validarCambioEstado(String nuevoEstado) {
        if (estaCerrado()) {
            throw new IllegalArgumentException(
                    "R1: el encargo " + codigo + " está Cerrado y no puede modificarse.");
        }
        if (nuevoEstado == null) {
            throw new IllegalArgumentException("Debe seleccionar un estado.");
        }
        if (!estado.equals(nuevoEstado) && !nuevoEstado.equals(getEstadoSiguiente())) {
            throw new IllegalArgumentException(
                    "R1: el estado solo puede avanzar de " + estado + " a " + getEstadoSiguiente() + ".");
        }
    }

    //R1. Un encargo en el último estado (Cerrado) no puede editarse ni eliminarse.
    public boolean estaCerrado() {
        return ESTADO_CERRADO.equals(estado);
    }

    // ----------------------------------------------------------------------
    // Valor calculado
    // ----------------------------------------------------------------------

    // R4. Aplica 10 % de descuento si la agrupación tiene 3 o más encargos asociados.
    protected double aplicarDescuentoPorCantidad(double valorBase) {
        if (tieneDescuentoPorCantidad()) {
            return valorBase * (1 - DESCUENTO_POR_CANTIDAD);
        }
        return valorBase;
    }

    // R4. Indica si al encargo se le aplica el descuento por cantidad.
    public boolean tieneDescuentoPorCantidad() {
        return agrupacion.getCantidadEncargos() >= ENCARGOS_PARA_DESCUENTO;
    }

    // Retorna el nombre del tipo: "Confección" o "Ajuste".
    public abstract String getTipo();
}
