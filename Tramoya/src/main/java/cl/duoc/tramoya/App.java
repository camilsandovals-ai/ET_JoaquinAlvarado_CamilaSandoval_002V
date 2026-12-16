package cl.duoc.tramoya;

import javafx.application.Application;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.stage.Stage;

import java.net.URL;

/**
 * Aplicación JavaFX: carga la vista principal y abre la ventana.
 */
public class App extends Application {

    private static final String VISTA_PRINCIPAL = "/cl/duoc/tramoya/view/principal.fxml";

    @Override
    public void start(Stage stage) throws Exception {
        URL rutaFxml = App.class.getResource(VISTA_PRINCIPAL);

        if (rutaFxml == null) {
            throw new IllegalStateException("No se encontró la vista principal: " + VISTA_PRINCIPAL);
        }

        Parent raiz = FXMLLoader.load(rutaFxml);

        stage.setTitle("Atelier Tramoya - Encargos de vestuario");
        stage.setScene(new Scene(raiz, 1150, 650));
        stage.show();
    }
}
