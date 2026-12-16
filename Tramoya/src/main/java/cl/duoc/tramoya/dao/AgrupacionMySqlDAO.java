package cl.duoc.tramoya.dao;

import cl.duoc.tramoya.config.ConexionBD;
import cl.duoc.tramoya.model.Agrupacion;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

public class AgrupacionMySqlDAO implements AgrupacionDAO {

    @Override
    public List<Agrupacion> obtenerTodas() {
        List<Agrupacion> agrupaciones = new ArrayList<>();
        String sql = "SELECT codigo, nombre FROM agrupacion ORDER BY nombre";

        try (Connection conexion = ConexionBD.obtenerConexion();
             PreparedStatement sentencia = conexion.prepareStatement(sql);
             ResultSet resultado = sentencia.executeQuery()) {

            while (resultado.next()) {
                agrupaciones.add(new Agrupacion(
                        resultado.getString("codigo"),
                        resultado.getString("nombre")
                ));
            }
        } catch (SQLException e) {
            throw new PersistenciaException("No fue posible obtener las agrupaciones: " + e.getMessage(), e);
        }
        return agrupaciones;
    }

    @Override
    public void insertar(Agrupacion agrupacion) {
        String sql = "INSERT INTO agrupacion (codigo, nombre) VALUES (?, ?)";

        try (Connection conexion = ConexionBD.obtenerConexion();
             PreparedStatement sentencia = conexion.prepareStatement(sql)) {

            sentencia.setString(1, agrupacion.getCodigo());
            sentencia.setString(2, agrupacion.getNombre());

            if (sentencia.executeUpdate() != 1) {
                throw new PersistenciaException("No fue posible registrar la agrupación.");
            }
        } catch (SQLException e) {
            throw new PersistenciaException("No fue posible registrar la agrupación: " + e.getMessage(), e);
        }
    }
}
