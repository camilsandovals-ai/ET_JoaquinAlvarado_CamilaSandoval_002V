package cl.duoc.tramoya.model;

import java.util.ArrayList;
import java.util.List;

public class Agrupacion {

    // Formato del código de la agrupación (decisión del equipo): AGR-001, AGR-002...
    private static final String FORMATO_CODIGO = "AGR-\\d{3}";

    private String codigo;
    private String nombre;

    // Encargos asociados: los vincula el repositorio al cargar desde la base de datos
    private final List<EncargoVestuario> encargos = new ArrayList<>();

    public Agrupacion(String codigo, String nombre) {
        setCodigo(codigo);
        setNombre(nombre);
    }

    public String getCodigo() {
        return codigo;
    }

    private void setCodigo(String codigo) {
        if (codigo == null || codigo.isBlank()) {
            throw new IllegalArgumentException("El código de la agrupación es obligatorio.");
        }
        String codigoLimpio = codigo.trim().toUpperCase();
        if (!codigoLimpio.matches(FORMATO_CODIGO)) {
            throw new IllegalArgumentException(
                    "El código de la agrupación debe tener el formato AGR-000 (por ejemplo, AGR-001).");
        }
        this.codigo = codigoLimpio;
    }

    public String getNombre() {
        return nombre;
    }

    public void setNombre(String nombre) {
        if (nombre == null || nombre.isBlank()) {
            throw new IllegalArgumentException("El nombre de la agrupación es obligatorio.");
        }
        if (nombre.trim().length() > 80) {
            throw new IllegalArgumentException("El nombre de la agrupación no puede superar 80 caracteres.");
        }
        this.nombre = nombre.trim();
    }

    public void agregarEncargo(EncargoVestuario encargo) {
        if (encargo != null && !encargos.contains(encargo)) {
            encargos.add(encargo);
        }
    }

    /**
     * ¿cómo sabe una agrupación cuáles son sus encargos?
     * Devuelve List.copyOf(encargos), una copia de solo lectura.
     * Así nadie puede agregar o quitar encargos desde fuera de la clase sin pasar por agregarEncargo().
     */
    public List<EncargoVestuario> getEncargos() {
        return List.copyOf(encargos);
    }

    public int getCantidadEncargos() {
        return encargos.size();
    }

    // El ComboBox del formulario muestra las agrupaciones con este texto
    @Override
    public String toString() {
        return codigo + " - " + nombre;
    }
}
