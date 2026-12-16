package cl.duoc.tramoya.model;

import java.time.LocalDate;
import java.util.List;

/**
 * C1. Tipo Ajuste: datos propios tipo de ajuste y zonas intervenidas.
 */
public class Ajuste extends EncargoVestuario {

    public static final String TIPO = "Ajuste";

    // Lista cerrada de tipos de ajuste (C7)
    public static final String AJUSTE_BASTA = "Basta";
    public static final String AJUSTE_CINTURA = "Cintura";
    public static final String AJUSTE_MANGAS = "Mangas";
    public static final List<String> TIPOS_AJUSTE = List.of(AJUSTE_BASTA, AJUSTE_CINTURA, AJUSTE_MANGAS);

    public static final int ZONAS_MINIMAS = 1;
    public static final int ZONAS_MAXIMAS = 4;

    private static final double VALOR_POR_ZONA = 5000;
    private static final double RECARGO_CINTURA = 3000;

    private String tipoAjuste;
    private int zonas;

    // Encargo nuevo
    public Ajuste(String codigo, String descripcion, int unidades, Agrupacion agrupacion,
                  String tipoAjuste, int zonas) {
        super(codigo, descripcion, unidades, agrupacion);
        setTipoAjuste(tipoAjuste);
        setZonas(zonas);
    }

    // Encargo ya registrado (desde la base de datos o al editar)
    public Ajuste(String codigo, String descripcion, LocalDate fechaRegistro, int unidades,
                  String estado, Agrupacion agrupacion, String tipoAjuste, int zonas) {
        super(codigo, descripcion, fechaRegistro, unidades, estado, agrupacion);
        setTipoAjuste(tipoAjuste);
        setZonas(zonas);
    }

    public String getTipoAjuste() {
        return tipoAjuste;
    }

    public void setTipoAjuste(String tipoAjuste) {
        if (tipoAjuste == null || !TIPOS_AJUSTE.contains(tipoAjuste)) {
            throw new IllegalArgumentException("El tipo de ajuste debe ser Basta, Cintura o Mangas.");
        }
        this.tipoAjuste = tipoAjuste;
    }

    public int getZonas() {
        return zonas;
    }

    public void setZonas(int zonas) {
        if (zonas < ZONAS_MINIMAS || zonas > ZONAS_MAXIMAS) {
            throw new IllegalArgumentException(
                    "Las zonas intervenidas deben estar entre " + ZONAS_MINIMAS + " y " + ZONAS_MAXIMAS + ".");
        }
        this.zonas = zonas;
    }

    /**
     * C2. ($5.000 por zona + $3.000 si es de cintura) x unidades,
     * con el descuento de R4 si corresponde.
     */
    @Override
    public double calcularValor() {
        double recargo = AJUSTE_CINTURA.equals(tipoAjuste) ? RECARGO_CINTURA : 0;
        double valorBase = (VALOR_POR_ZONA * zonas + recargo) * getUnidades();
        return aplicarDescuentoPorCantidad(valorBase);
    }

    @Override
    public String getTipo() {
        return TIPO;
    }
}
