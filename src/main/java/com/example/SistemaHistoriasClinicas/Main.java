package com.example.SistemaHistoriasClinicas;

import javafx.application.Application;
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

public class Main extends Application {

    private static final Logger log = LoggerFactory.getLogger(Main.class);

    private static final double TAMANO_RESTAURADO_ANCHO = 1220;
    private static final double TAMANO_RESTAURADO_ALTO = 860;
    private static final double TAMANO_MINIMO_ANCHO = 900;
    private static final double TAMANO_MINIMO_ALTO = 650;

    private ConfigurableApplicationContext springContext;

    @Override
    public void init() {
        springContext = new SpringApplicationBuilder(
                SistemaHistoriasClinicasApplication.class
        )
                .web(WebApplicationType.NONE)
                .run();
    }

    @Override
    public void start(Stage stage) throws Exception {
        FXMLLoader loader = new FXMLLoader(
                getClass().getResource("/Vistas/Inicio.fxml")
        );

        loader.setControllerFactory(springContext::getBean);

        Parent root = loader.load();

        Scene scene = new Scene(root);

        stage.setTitle("Sistema de Historias Clínicas");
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