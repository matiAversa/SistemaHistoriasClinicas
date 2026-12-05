package com.example.SistemaHistoriasClinicas;

import com.example.SistemaHistoriasClinicas.Alertas.AlertClass;
import com.example.SistemaHistoriasClinicas.Controllers.ActivacionController;
import com.example.SistemaHistoriasClinicas.Controllers.Ventanas;
import com.example.SistemaHistoriasClinicas.Licencias.LicenciaService;
import com.example.SistemaHistoriasClinicas.Sistema.UbicacionDeDatos;
import javafx.application.Application;
import javafx.application.Platform;
import javafx.scene.control.Alert;
import javafx.fxml.FXMLLoader;
import javafx.geometry.Rectangle2D;
import javafx.stage.Screen;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.stage.Stage;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.WebApplicationType;
import org.springframework.boot.builder.SpringApplicationBuilder;
import org.springframework.context.ConfigurableApplicationContext;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

public class Main extends Application {

    private static final Logger log = LoggerFactory.getLogger(Main.class);

    private static final double TAMANO_RESTAURADO_ANCHO = 1220;
    private static final double TAMANO_RESTAURADO_ALTO = 860;
    private static final double TAMANO_MINIMO_ANCHO = 900;
    private static final double TAMANO_MINIMO_ALTO = 650;

    private ConfigurableApplicationContext springContext;

    @Override
    public void init() throws IOException {
        // Todo (base, adjuntos, licencia, registros) va a una sola carpeta de datos.
        Path datos = UbicacionDeDatos.resolver();
        Files.createDirectories(datos);
        System.setProperty("app.datos", datos.toString().replace('\\', '/'));
        System.setProperty("app.logs", datos.resolve("logs").toString());
        log.info("Carpeta de datos: {}", datos);

        springContext = new SpringApplicationBuilder(
                SistemaHistoriasClinicasApplication.class
        )
                .web(WebApplicationType.NONE)
                .run();
    }

    @Override
    public void start(Stage stage) throws Exception {
        // Licencia: con una válida para esta computadora se va al inicio; si no, a activación.
        LicenciaService.Estado estado;
        try {
            estado = springContext.getBean(LicenciaService.class).revisarLicenciaGuardada();
        } catch (IllegalStateException e) {
            log.error("No se puede verificar la licencia", e);
            AlertClass.mostrarMensaje(Alert.AlertType.ERROR, "No se puede iniciar", e.getMessage());
            Platform.exit();
            return;
        }

        FXMLLoader loader = new FXMLLoader(getClass().getResource(
                estado.activa() ? "/Vistas/Inicio.fxml" : "/Vistas/Activacion.fxml"
        ));

        loader.setControllerFactory(springContext::getBean);

        Parent root;
        if (estado.activa()) {
            Ventanas.setLicenciatario(estado.licencia().cliente());
            root = loader.load();
            stage.setTitle(Ventanas.TITULO_INICIO);
        } else {
            root = loader.load();
            ActivacionController activacion = loader.getController();
            activacion.setMotivo(estado.motivo());
            stage.setTitle(ActivacionController.TITULO);
        }

        Scene scene = new Scene(root);
        stage.setScene(scene);

        // Tamaño al "restaurar" la ventana: grande, pero sin pasarse de la pantalla.
        Rectangle2D escritorio = Screen.getPrimary().getVisualBounds();
        stage.setWidth(Math.min(TAMANO_RESTAURADO_ANCHO, escritorio.getWidth()));
        stage.setHeight(Math.min(TAMANO_RESTAURADO_ALTO, escritorio.getHeight()));
        stage.setMinWidth(Math.min(TAMANO_MINIMO_ANCHO, escritorio.getWidth()));
        stage.setMinHeight(Math.min(TAMANO_MINIMO_ALTO, escritorio.getHeight()));
        stage.centerOnScreen();

        // Arranca maximizada. Al cambiar de pantalla se conservan tamaño y posición
        // (ver Controllers.Ventanas).
        stage.setMaximized(true);
        stage.show();
    }

    @Override
    public void stop() {
        if (springContext != null) {
            springContext.close();
        }
    }

    public static void main(String[] args) {
        Thread.setDefaultUncaughtExceptionHandler((hilo, error) ->
                log.error("Error no controlado en el hilo {}", hilo.getName(), error)
        );
        launch(args);
    }
}