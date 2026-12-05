package com.example.SistemaHistoriasClinicas.Controllers;

import com.example.SistemaHistoriasClinicas.Adjuntos.SelectorDeArchivos;
import com.example.SistemaHistoriasClinicas.Alertas.AlertClass;
import com.example.SistemaHistoriasClinicas.Licencias.Licencia;
import com.example.SistemaHistoriasClinicas.Licencias.LicenciaInvalidaException;
import com.example.SistemaHistoriasClinicas.Licencias.LicenciaService;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.TextArea;
import javafx.scene.control.TextField;
import javafx.scene.input.Clipboard;
import javafx.scene.input.ClipboardContent;
import javafx.stage.Stage;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.config.ConfigurableBeanFactory;
import org.springframework.context.ApplicationContext;
import org.springframework.context.annotation.Scope;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Optional;

/**
 * Pantalla que aparece mientras la computadora no tiene una licencia válida.
 * Prototype: cada vez que se carga la vista se crea un controlador nuevo.
 */
@Component
@Scope(ConfigurableBeanFactory.SCOPE_PROTOTYPE)
public class ActivacionController {

    public static final String TITULO = "Activación — " + Ventanas.TITULO_INICIO;

    private static final Logger log = LoggerFactory.getLogger(ActivacionController.class);

    private final LicenciaService licenciaService;
    private final SelectorDeArchivos selectorDeArchivos;
    private final ApplicationContext applicationContext;

    @FXML
    private Label motivoLabel;

    @FXML
    private TextField codigoEquipoValor;

    @FXML
    private Label copiadoLabel;

    @FXML
    private Button copiarButton;

    @FXML
    private TextArea codigoActivacionInput;

    @FXML
    private Button activarButton;

    @FXML
    private Button cargarArchivoButton;

    public ActivacionController(
            LicenciaService licenciaService,
            SelectorDeArchivos selectorDeArchivos,
            ApplicationContext applicationContext) {
        this.licenciaService = licenciaService;
        this.selectorDeArchivos = selectorDeArchivos;
        this.applicationContext = applicationContext;
    }

    @FXML
    private void initialize() {
        try {
            codigoEquipoValor.setText(licenciaService.codigoDeEquipo());
        } catch (IllegalStateException e) {
            log.error("No se pudo calcular el código de equipo", e);
            setMotivo(e.getMessage() + " No se puede activar el sistema: contactá a tu proveedor.");
            copiarButton.setDisable(true);
            activarButton.setDisable(true);
            cargarArchivoButton.setDisable(true);
        }
    }

    /** Explica por qué se pide activación (por ejemplo, una licencia de otra computadora). */
    public void setMotivo(String motivo) {
        boolean hayMotivo = motivo != null && !motivo.isBlank();
        motivoLabel.setText(hayMotivo ? motivo : "");
        motivoLabel.setVisible(hayMotivo);
        motivoLabel.setManaged(hayMotivo);
    }

    @FXML
    private void copiarCodigoDeEquipo() {
        ClipboardContent contenido = new ClipboardContent();
        contenido.putString(codigoEquipoValor.getText());
        Clipboard.getSystemClipboard().setContent(contenido);
        copiadoLabel.setText("Código copiado. Pegalo en el mensaje para tu proveedor.");
        copiadoLabel.setVisible(true);
        copiadoLabel.setManaged(true);
    }

    @FXML
    private void activar() {
        activarCon(codigoActivacionInput.getText());
    }

    @FXML
    private void cargarArchivo() {
        Optional<Path> archivo = selectorDeArchivos.elegirLicencia(codigoActivacionInput.getScene().getWindow());
        if (archivo.isEmpty()) {
            return;
        }
        String contenido;
        try {
            contenido = Files.readString(archivo.get(), StandardCharsets.UTF_8);
        } catch (IOException e) {
            log.error("No se pudo leer el archivo de licencia {}", archivo.get(), e);
            AlertClass.mostrarMensaje(Alert.AlertType.ERROR, "No se pudo leer el archivo",
                    "No se pudo leer " + archivo.get().getFileName() + ".");
            return;
        }
        codigoActivacionInput.setText(contenido.strip());
        activarCon(contenido);
    }

    private void activarCon(String texto) {
        Licencia licencia;
        try {
            licencia = licenciaService.activar(texto);
        } catch (LicenciaInvalidaException e) {
            AlertClass.mostrarMensaje(Alert.AlertType.WARNING, "No se pudo activar", e.getMessage());
            return;
        } catch (IllegalStateException e) {
            log.error("No se puede activar", e);
            AlertClass.mostrarMensaje(Alert.AlertType.ERROR, "No se puede activar", e.getMessage());
            return;
        }

        Ventanas.setLicenciatario(licencia.cliente());
        AlertClass.mostrarMensaje("Sistema activado",
                "El sistema quedó activado en esta computadora.\nLicenciado a: " + licencia.cliente());
        abrirInicio();
    }

    private void abrirInicio() {
        try {
            FXMLLoader loader = new FXMLLoader(getClass().getResource("/Vistas/Inicio.fxml"));
            loader.setControllerFactory(applicationContext::getBean);
            Parent inicio = loader.load();
            Stage ventanaActual = (Stage) codigoActivacionInput.getScene().getWindow();
            Ventanas.mostrar(ventanaActual, inicio, Ventanas.TITULO_INICIO);
        } catch (IOException e) {
            log.error("No se pudo abrir el inicio", e);
            AlertClass.mostrarMensaje(Alert.AlertType.ERROR, "Error", "No se pudo abrir la pantalla de inicio.");
        }
    }
}
