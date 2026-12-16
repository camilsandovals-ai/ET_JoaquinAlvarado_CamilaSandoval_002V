package cl.duoc.tramoya.repository;

import cl.duoc.tramoya.dao.AgrupacionDAO;
import cl.duoc.tramoya.dao.EncargoDAO;
import cl.duoc.tramoya.model.Agrupacion;
import cl.duoc.tramoya.model.EncargoVestuario;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

public class EncargoRepository {

    // R2. Límite por entidad relacionada: máximo 5 encargos por agrupación
    public static final int MAXIMO_ENCARGOS_POR_AGRUPACION = 5;

    // R3. Capacidad por tipo: máximo 8 encargos activos (no Cerrados) por tipo
    public static final int MAXIMO_ACTIVOS_POR_TIPO = 8;

    private final EncargoDAO encargoDAO;
    private final AgrupacionDAO agrupacionDAO;

    private final List<Agrupacion> agrupaciones = new ArrayList<>();
    private final List<EncargoVestuario> encargos = new ArrayList<>();

    public EncargoRepository(EncargoDAO encargoDAO, AgrupacionDAO agrupacionDAO) {
        this.encargoDAO = Objects.requireNonNull(encargoDAO);
        this.agrupacionDAO = Objects.requireNonNull(agrupacionDAO);
    }

    // ----------------------------------------------------------------------
    // READ
    // ----------------------------------------------------------------------

    public void cargar() {
        List<Agrupacion> agrupacionesLeidas = agrupacionDAO.obtenerTodas();
        List<EncargoVestuario> encargosLeidos = encargoDAO.obtenerTodos(agrupacionesLeidas);

        for (EncargoVestuario encargo : encargosLeidos) {
            encargo.getAgrupacion().agregarEncargo(encargo);
        }

        agrupaciones.clear();
        agrupaciones.addAll(agrupacionesLeidas);
        encargos.clear();
        encargos.addAll(encargosLeidos);
    }

    public List<EncargoVestuario> listarEncargos() {
        return List.copyOf(encargos);
    }

    public List<Agrupacion> listarAgrupaciones() {
        return List.copyOf(agrupaciones);
    }

    // ----------------------------------------------------------------------
    // CREATE
    // ----------------------------------------------------------------------

    public void registrar(EncargoVestuario nuevo) {
        Objects.requireNonNull(nuevo);

        // C5. El código no se repite
        if (buscarEncargo(nuevo.getCodigo()) != null) {
            throw new IllegalArgumentException("Ya existe un encargo con el código " + nuevo.getCodigo() + ".");
        }

        // R2. Límite por agrupación
        validarLimitePorAgrupacion(nuevo.getAgrupacion().getCodigo());

        // R3. Capacidad por tipo (sin contar los encargos Cerrados)
        int activosDelTipo = contarActivosPorTipo(nuevo.getTipo());
        if (activosDelTipo >= MAXIMO_ACTIVOS_POR_TIPO) {
            throw new IllegalArgumentException("R3: ya hay " + activosDelTipo + " encargos activos de tipo "
                    + nuevo.getTipo() + " (máximo " + MAXIMO_ACTIVOS_POR_TIPO
                    + "). Cierre alguno antes de registrar otro.");
        }

        // RF1. Si la agrupación es nueva, se registra en este momento
        asegurarAgrupacion(nuevo.getAgrupacion());

        encargoDAO.insertar(nuevo);
        cargar();   // vuelve a leer: recalcula relaciones y descuentos (R4)
    }

    // ----------------------------------------------------------------------
    // UPDATE
    // ----------------------------------------------------------------------

    public void actualizar(EncargoVestuario actualizado) {
        Objects.requireNonNull(actualizado);

        EncargoVestuario original = buscarEncargo(actualizado.getCodigo());
        if (original == null) {
            throw new IllegalArgumentException("No existe un encargo con el código " + actualizado.getCodigo() + ".");
        }

        // R1. Un encargo Cerrado no se edita y el estado solo avanza al siguiente
        original.validarCambioEstado(actualizado.getEstado());

        // R2. Si cambia de agrupación, la nueva no puede superar el límite
        String codigoAgrupacionNueva = actualizado.getAgrupacion().getCodigo();
        if (!codigoAgrupacionNueva.equals(original.getAgrupacion().getCodigo())) {
            validarLimitePorAgrupacion(codigoAgrupacionNueva);
        }

        asegurarAgrupacion(actualizado.getAgrupacion());

        encargoDAO.actualizar(actualizado);
        cargar();
    }

    /**
     * R1. Avance de estado: pasa el encargo al estado siguiente en el orden
     * Registrado -> En proceso -> Listo -> Cerrado. No permite saltar ni retroceder.
     */
    public String avanzarEstado(String codigo) {
        EncargoVestuario original = buscarEncargo(codigo);
        if (original == null) {
            throw new IllegalArgumentException("No existe un encargo con el código " + codigo + ".");
        }

        String siguiente = original.getEstadoSiguiente();
        if (siguiente == null) {
            throw new IllegalArgumentException("R1: el encargo " + codigo
                    + " ya está Cerrado y no puede cambiar de estado.");
        }
        original.validarCambioEstado(siguiente);

        encargoDAO.actualizarEstado(codigo, siguiente);
        cargar();   // R3: un encargo Cerrado deja de contar como activo
        return siguiente;
    }

    // ----------------------------------------------------------------------
    // DELETE
    // ----------------------------------------------------------------------

    public void eliminar(String codigo) {
        EncargoVestuario original = buscarEncargo(codigo);
        if (original == null) {
            throw new IllegalArgumentException("No existe un encargo con el código " + codigo + ".");
        }

        // R1. Un encargo Cerrado no puede eliminarse
        if (original.estaCerrado()) {
            throw new IllegalArgumentException("R1: el encargo " + codigo + " está Cerrado y no puede eliminarse.");
        }

        encargoDAO.eliminar(codigo);
        cargar();
    }

    // ----------------------------------------------------------------------
    // Indicadores (I4)
    // ----------------------------------------------------------------------

    public int contarEncargos() {
        return encargos.size();
    }

    public double sumarValores() {
        double total = 0;
        for (EncargoVestuario encargo : encargos) {
            total += encargo.calcularValor();   // polimorfismo: cada tipo calcula su valor
        }
        return total;
    }

    // ----------------------------------------------------------------------
    // Métodos auxiliares
    // ----------------------------------------------------------------------

    private EncargoVestuario buscarEncargo(String codigo) {
        for (EncargoVestuario encargo : encargos) {
            if (encargo.getCodigo().equalsIgnoreCase(codigo)) {
                return encargo;
            }
        }
        return null;
    }

    private Agrupacion buscarAgrupacion(String codigo) {
        for (Agrupacion agrupacion : agrupaciones) {
            if (agrupacion.getCodigo().equalsIgnoreCase(codigo)) {
                return agrupacion;
            }
        }
        return null;
    }

    // R2. Rechaza si la agrupación ya tiene el máximo de encargos
    private void validarLimitePorAgrupacion(String codigoAgrupacion) {
        Agrupacion existente = buscarAgrupacion(codigoAgrupacion);
        if (existente != null && existente.getCantidadEncargos() >= MAXIMO_ENCARGOS_POR_AGRUPACION) {
            throw new IllegalArgumentException("R2: la agrupación " + existente.getNombre() + " ya tiene "
                    + MAXIMO_ENCARGOS_POR_AGRUPACION + " encargos, que es el máximo permitido.");
        }
    }

    // R3. Cuenta los encargos del tipo indicado que no están Cerrados
    private int contarActivosPorTipo(String tipo) {
        int cantidad = 0;
        for (EncargoVestuario encargo : encargos) {
            if (encargo.getTipo().equals(tipo) && !encargo.estaCerrado()) {
                cantidad++;
            }
        }
        return cantidad;
    }

    private void asegurarAgrupacion(Agrupacion agrupacion) {
        Agrupacion existente = buscarAgrupacion(agrupacion.getCodigo());
        if (existente == null) {
            agrupacionDAO.insertar(agrupacion);
            // Se agrega a la lista en memoria: si luego falla el encargo, no se intenta insertar dos veces
            agrupaciones.add(agrupacion);
        } else if (!existente.getNombre().equalsIgnoreCase(agrupacion.getNombre())) {
            throw new IllegalArgumentException("El código " + agrupacion.getCodigo()
                    + " ya pertenece a la agrupación " + existente.getNombre()
                    + ". Selecciónela de la lista o use otro código.");
        }
    }
}
