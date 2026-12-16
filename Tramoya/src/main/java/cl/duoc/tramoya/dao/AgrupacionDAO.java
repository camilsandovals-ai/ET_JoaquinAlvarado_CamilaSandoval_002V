package cl.duoc.tramoya.dao;

import cl.duoc.tramoya.model.Agrupacion;

import java.util.List;

public interface AgrupacionDAO {

    List<Agrupacion> obtenerTodas();

    void insertar(Agrupacion agrupacion);
}
