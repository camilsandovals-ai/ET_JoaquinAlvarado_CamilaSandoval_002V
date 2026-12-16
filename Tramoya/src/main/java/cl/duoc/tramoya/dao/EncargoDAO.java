package cl.duoc.tramoya.dao;

import cl.duoc.tramoya.model.Agrupacion;
import cl.duoc.tramoya.model.EncargoVestuario;

import java.util.List;

public interface EncargoDAO {

    List<EncargoVestuario> obtenerTodos(List<Agrupacion> agrupaciones);

    void insertar(EncargoVestuario encargo);

    void actualizar(EncargoVestuario encargo);

    void actualizarEstado(String codigo, String nuevoEstado);

    void eliminar(String codigo);
}
