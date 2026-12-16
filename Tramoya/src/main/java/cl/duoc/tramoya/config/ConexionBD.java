package cl.duoc.tramoya.config;

import java.io.IOException;
import java.io.InputStream;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;

import java.util.Properties;

public class ConexionBD {

    private static final String ARCHIVO =
            "/database.properties";

    // Clase utilitaria: no se crean objetos de ella
    private ConexionBD() {
    }

    public static Connection obtenerConexion()
            throws SQLException {

        Properties propiedades =
                cargarPropiedades();

        String url =
                propiedades.getProperty("db.url");

        String usuario =
                propiedades.getProperty("db.user");

        String password =
                propiedades.getProperty("db.password");

        return DriverManager.getConnection(
                url,
                usuario,
                password
        );
    }

    public static void cerrarConexion(Connection conexion)
            throws SQLException {

        if (conexion != null && !conexion.isClosed()) {
            conexion.close();
        }
    }

    // Lee database.properties desde resources. Los errores se lanzan como
    // SQLException para que el DAO los transforme en PersistenciaException
    private static Properties cargarPropiedades() throws SQLException {

        Properties propiedades = new Properties();

        try (InputStream input = ConexionBD.class
                             .getResourceAsStream(ARCHIVO)) {

            if (input == null) {

                throw new SQLException(
                        "No se encontró "
                                + "database.properties"
                );
            }
            propiedades.load(input);
            return propiedades;

        } catch (IOException e) {

            throw new SQLException(
                    "No fue posible cargar "
                            + "database.properties",
                    e
            );
        }
    }
}
