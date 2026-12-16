package cl.duoc.tramoya.model;

import java.time.LocalDate;
import java.util.List;

/**
 * C1. Tipo Confección: datos propios prenda y metros de tela requerida.
 */
public class Confeccion extends EncargoVestuario {

    public static final String TIPO = "Confección";

    // Lista cerrada de prendas (C7)
    public static final String PRENDA_VESTIDO = "Vestido";
    public static final String PRENDA_CHAQUETA = "Chaqueta";
    public static final String PRENDA_PANTALON = "Pantalón";
    public static final List<String> PRENDAS = List.of(PRENDA_VESTIDO, PRENDA_CHAQUETA, PRENDA_PANTALON);

    public static final double METROS_MINIMOS = 0.5;
    public static final double METROS_MAXIMOS = 8.0;

    private static final double VALOR_POR_METRO = 12000;
    private static final double TARIFA_VESTIDO = 8000;
    private static final double TARIFA_CHAQUETA = 10000;
    private static final double TARIFA_PANTALON = 6000;

    private String prenda;
    private double metrosTela;

    // Encargo nuevo
    public Confeccion(String codigo, String descripcion, int unidades, Agrupacion agrupacion,
                      String prenda, double metrosTela) {
        super(codigo, descripcion, unidades, agrupacion);
        setPrenda(prenda);
        setMetrosTela(metrosTela);
    }

    // Encargo ya registrado (desde la base de datos o al editar)
    public Confeccion(String codigo, String descripcion, LocalDate fechaRegistro, int unidades,
                      String estado, Agrupacion agrupacion, String prenda, double metrosTela) {
        super(codigo, descripcion, fechaRegistro, unidades, estado, agrupacion);
        setPrenda(prenda);
        setMetrosTela(metrosTela);
    }

    public String getPrenda() {
        return prenda;
    }

    public void setPrenda(String prenda) {
        if (prenda == null || !PRENDAS.contains(prenda)) {
            throw new IllegalArgumentException("La prenda debe ser Vestido, Chaqueta o Pantalón.");
        }
        this.prenda = prenda;
    }

    public double getMetrosTela() {
        return metrosTela;
    }

    public void setMetrosTela(double metrosTela) {
        if (metrosTela < METROS_MINIMOS || metrosTela > METROS_MAXIMOS) {
            throw new IllegalArgumentException("La tela requerida debe estar entre 0,5 y 8 metros.");
        }
        this.metrosTela = metrosTela;
    }

    private double getTarifaBase() {
        if (PRENDA_VESTIDO.equals(prenda)) {
            return TARIFA_VESTIDO;
        }
        if (PRENDA_CHAQUETA.equals(prenda)) {
            return TARIFA_CHAQUETA;
        }
        return TARIFA_PANTALON;
    }

    /**
     * C2. ($12.000 por metro de tela + tarifa base de la prenda) x unidades,
     * con el descuento de R4 si corresponde.
     */
    @Override
    public double calcularValor() {
        double valorBase = (VALOR_POR_METRO * metrosTela + getTarifaBase()) * getUnidades();
        return aplicarDescuentoPorCantidad(valorBase);
    }

    @Override
    public String getTipo() {
        return TIPO;
    }
}
