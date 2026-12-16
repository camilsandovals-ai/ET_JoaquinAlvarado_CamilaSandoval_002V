package cl.duoc.tramoya.dao;

import cl.duoc.tramoya.config.ConexionBD;
import cl.duoc.tramoya.model.Agrupacion;
import cl.duoc.tramoya.model.Ajuste;
import cl.duoc.tramoya.model.Confeccion;
import cl.duoc.tramoya.model.EncargoVestuario;

import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Types;
import java.util.ArrayList;
import java.util.List;

public class EncargoMySqlDAO implements EncargoDAO {

    // Deben coincidir con los id de la tabla tipo_encargo
    private static final int TIPO_CONFECCION = 1;
    private static final int TIPO_AJUSTE = 2;

    @Override
    public List<EncargoVestuario> obtenerTodos(List<Agrupacion> agrupaciones) {
        List<EncargoVestuario> encargos = new ArrayList<>();
        String sql = "SELECT codigo, tipo_id, agrupacion_codigo, descripcion, fecha_registro, "
                + "unidades, estado, prenda, metros_tela, tipo_ajuste, zonas "
                + "FROM encargo ORDER BY codigo";

        try (Connection conexion = ConexionBD.obtenerConexion();
             PreparedStatement sentencia = conexion.prepareStatement(sql);
             ResultSet resultado = sentencia.executeQuery()) {

            while (resultado.next()) {
                encargos.add(mapearEncargo(resultado, agrupaciones));
            }
        } catch (SQLException e) {
            throw new PersistenciaException("No fue posible obtener los encargos: " + e.getMessage(), e);
        }
        return encargos;
    }

    @Override
    public void insertar(EncargoVestuario encargo) {
        // 11 columnas = 11 marcadores
        String sql = "INSERT INTO encargo (codigo, tipo_id, agrupacion_codigo, descripcion, fecha_registro, "
                + "unidades, estado, prenda, metros_tela, tipo_ajuste, zonas) "
                + "VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)";

        try (Connection conexion = ConexionBD.obtenerConexion();
             PreparedStatement sentencia = conexion.prepareStatement(sql)) {

            sentencia.setString(1, encargo.getCodigo());
            sentencia.setInt(2, obtenerTipoId(encargo));
            sentencia.setString(3, encargo.getAgrupacion().getCodigo());
            sentencia.setString(4, encargo.getDescripcion());
            sentencia.setDate(5, Date.valueOf(encargo.getFechaRegistro()));   // LocalDate -> DATE
            sentencia.setInt(6, encargo.getUnidades());
            sentencia.setString(7, encargo.getEstado());
            asignarDatosPropios(sentencia, encargo, 8);                       // parámetros 8 a 11

            if (sentencia.executeUpdate() != 1) {
                throw new PersistenciaException("No fue posible registrar el encargo.");
            }
        } catch (SQLException e) {
            throw new PersistenciaException("No fue posible registrar el encargo: " + e.getMessage(), e);
        }
    }

    @Override
    public void actualizar(EncargoVestuario encargo) {
        // C5: el código no se actualiza (va en el WHERE); el tipo y la fecha tampoco cambian
        String sql = "UPDATE encargo SET agrupacion_codigo = ?, descripcion = ?, unidades = ?, estado = ?, "
                + "prenda = ?, metros_tela = ?, tipo_ajuste = ?, zonas = ? "
                + "WHERE codigo = ?";

        try (Connection conexion = ConexionBD.obtenerConexion();
             PreparedStatement sentencia = conexion.prepareStatement(sql)) {

            sentencia.setString(1, encargo.getAgrupacion().getCodigo());
            sentencia.setString(2, encargo.getDescripcion());
            sentencia.setInt(3, encargo.getUnidades());
            sentencia.setString(4, encargo.getEstado());
            asignarDatosPropios(sentencia, encargo, 5);    // parámetros 5 a 8
            sentencia.setString(9, encargo.getCodigo());   // parámetro 9: el WHERE

            if (sentencia.executeUpdate() != 1) {
                throw new PersistenciaException("No existe un encargo con código " + encargo.getCodigo() + ".");
            }
        } catch (SQLException e) {
            throw new PersistenciaException("No fue posible actualizar el encargo: " + e.getMessage(), e);
        }
    }

    @Override
    public void actualizarEstado(String codigo, String nuevoEstado) {
        String sql = "UPDATE encargo SET estado = ? WHERE codigo = ?";

        try (Connection conexion = ConexionBD.obtenerConexion();
             PreparedStatement sentencia = conexion.prepareStatement(sql)) {

            sentencia.setString(1, nuevoEstado);
            sentencia.setString(2, codigo);

            if (sentencia.executeUpdate() != 1) {
                throw new PersistenciaException("No existe un encargo con código " + codigo + ".");
            }
        } catch (SQLException e) {
            throw new PersistenciaException("No fue posible cambiar el estado del encargo: " + e.getMessage(), e);
        }
    }

    @Override
    public void eliminar(String codigo) {
        String sql = "DELETE FROM encargo WHERE codigo = ?";

        try (Connection conexion = ConexionBD.obtenerConexion();
             PreparedStatement sentencia = conexion.prepareStatement(sql)) {

            sentencia.setString(1, codigo);

            if (sentencia.executeUpdate() != 1) {
                throw new PersistenciaException("No existe un encargo con código " + codigo + ".");
            }
        } catch (SQLException e) {
            throw new PersistenciaException("No fue posible eliminar el encargo: " + e.getMessage(), e);
        }
    }

    // ----------------------------------------------------------------------
    // Métodos auxiliares
    // ----------------------------------------------------------------------

    // Convierte la fila actual en una Confeccion o un Ajuste
    private EncargoVestuario mapearEncargo(ResultSet resultado, List<Agrupacion> agrupaciones)
            throws SQLException {

        String codigoAgrupacion = resultado.getString("agrupacion_codigo");
        Agrupacion agrupacion = buscarAgrupacion(agrupaciones, codigoAgrupacion);
        if (agrupacion == null) {
            throw new SQLException("No existe la agrupación " + codigoAgrupacion + ".");
        }

        int tipoId = resultado.getInt("tipo_id");
        String codigo = resultado.getString("codigo");
        String descripcion = resultado.getString("descripcion");
        int unidades = resultado.getInt("unidades");
        String estado = resultado.getString("estado");

        if (tipoId == TIPO_CONFECCION) {
            return new Confeccion(
                    codigo, descripcion,
                    resultado.getDate("fecha_registro").toLocalDate(),   // DATE -> LocalDate
                    unidades, estado, agrupacion,
                    resultado.getString("prenda"),
                    resultado.getDouble("metros_tela")
            );
        }
        if (tipoId == TIPO_AJUSTE) {
            return new Ajuste(
                    codigo, descripcion,
                    resultado.getDate("fecha_registro").toLocalDate(),
                    unidades, estado, agrupacion,
                    resultado.getString("tipo_ajuste"),
                    resultado.getInt("zonas")
            );
        }
        // Se lanza dentro del try de obtenerTodos, así que termina como PersistenciaException
        throw new SQLException("Tipo de encargo desconocido: " + tipoId);
    }

    private Agrupacion buscarAgrupacion(List<Agrupacion> agrupaciones, String codigo) {
        for (Agrupacion agrupacion : agrupaciones) {
            if (agrupacion.getCodigo().equals(codigo)) {
                return agrupacion;
            }
        }
        return null;
    }

    private int obtenerTipoId(EncargoVestuario encargo) throws SQLException {
        if (encargo instanceof Confeccion) {
            return TIPO_CONFECCION;
        }
        if (encargo instanceof Ajuste) {
            return TIPO_AJUSTE;
        }
        throw new SQLException("Tipo de encargo no soportado.");
    }

    /**
     * Asigna prenda, metros de tela, tipo de ajuste y zonas desde la posición indicada.
     * Las columnas que no corresponden al tipo quedan en NULL.
     */
    private void asignarDatosPropios(PreparedStatement sentencia, EncargoVestuario encargo, int inicio)
            throws SQLException {

        if (encargo instanceof Confeccion confeccion) {
            sentencia.setString(inicio, confeccion.getPrenda());
            sentencia.setDouble(inicio + 1, confeccion.getMetrosTela());
            sentencia.setNull(inicio + 2, Types.VARCHAR);
            sentencia.setNull(inicio + 3, Types.INTEGER);
        } else if (encargo instanceof Ajuste ajuste) {
            sentencia.setNull(inicio, Types.VARCHAR);
            sentencia.setNull(inicio + 1, Types.DECIMAL);
            sentencia.setString(inicio + 2, ajuste.getTipoAjuste());
            sentencia.setInt(inicio + 3, ajuste.getZonas());
        } else {
            throw new SQLException("Tipo de encargo no soportado.");
        }
    }
}
