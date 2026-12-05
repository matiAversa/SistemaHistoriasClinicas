package com.example.SistemaHistoriasClinicas.Controllers;

import com.example.SistemaHistoriasClinicas.Adjuntos.AbridorDeArchivos;
import com.example.SistemaHistoriasClinicas.Adjuntos.TipoDeArchivo;
import com.example.SistemaHistoriasClinicas.Alertas.AlertClass;
import com.example.SistemaHistoriasClinicas.Models.ArchivoAdjunto;
import com.example.SistemaHistoriasClinicas.Models.Consulta;
import com.example.SistemaHistoriasClinicas.Models.Paciente;
import com.example.SistemaHistoriasClinicas.Models.ValorDatoLaboratorio;
import com.example.SistemaHistoriasClinicas.Services.ArchivoAdjuntoService;
import com.example.SistemaHistoriasClinicas.Services.ValorDatoLaboratorioService;
import javafx.application.Platform;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.Hyperlink;
import javafx.scene.control.Label;
import javafx.scene.control.ListCell;
import javafx.scene.control.ListView;
import javafx.scene.control.Tooltip;
import javafx.scene.layout.VBox;
import javafx.stage.Stage;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.config.ConfigurableBeanFactory;
import org.springframework.context.ApplicationContext;
import org.springframework.context.annotation.Scope;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.math.BigDecimal;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

/**
 * Prototype: cada vez que se carga la vista se crea un controlador nuevo, así no
 * queda estado (paciente, valores de laboratorio, etc.) de una pantalla anterior.
 */
@Component
@Scope(ConfigurableBeanFactory.SCOPE_PROTOTYPE)
public class InformacionDeConsultaController {

    private static final Logger log = LoggerFactory.getLogger(InformacionDeConsultaController.class);

    private final ValorDatoLaboratorioService valorDatoLaboratorioService;
    private final ArchivoAdjuntoService archivoAdjuntoService;
    private final AbridorDeArchivos abridorDeArchivos;
    private final ApplicationContext applicationContext;

    private Paciente paciente;

    @FXML
    private Label datosDeConsultaValor;

    @FXML
    private Label diagnosticoValor;

    @FXML
    private ListView<ValorDatoLaboratorio> valoresLista;

    @FXML
    private VBox adjuntosContenedor;

    public InformacionDeConsultaController(
            ValorDatoLaboratorioService valorDatoLaboratorioService,
            ArchivoAdjuntoService archivoAdjuntoService,
            AbridorDeArchivos abridorDeArchivos,
            ApplicationContext applicationContext) {
        this.valorDatoLaboratorioService = valorDatoLaboratorioService;
        this.archivoAdjuntoService = archivoAdjuntoService;
        this.abridorDeArchivos = abridorDeArchivos;
        this.applicationContext = applicationContext;
    }

    @FXML
    private void initialize() {
        valoresLista.setCellFactory(lista -> new ListCell<>() {
            @Override
            protected void updateItem(ValorDatoLaboratorio valor, boolean empty) {
                super.updateItem(valor, empty);
                if (empty || valor == null || valor.getDatoLaboratorio() == null) {
                    setText(null);
                    return;
                }
                String nombre = valor.getDatoLaboratorio().getNombre() == null
                        ? ""
                        : valor.getDatoLaboratorio().getNombre();
                setText(nombre + ": " + formatearValor(valor.getValor()));
            }
        });
    }

    public void setConsulta(Consulta consulta, Paciente paciente) {
        this.paciente = paciente;
        datosDeConsultaValor.setText(textoOVacio(consulta.getDatosDeConsulta()));
        diagnosticoValor.setText(textoOVacio(consulta.getDiagnostico()));
        valoresLista.getItems().setAll(valorDatoLaboratorioService.listarPorConsulta(consulta.getId()));
        mostrarAdjuntos(archivoAdjuntoService.listarPorConsulta(consulta.getId()));
    }

    /** Solo lectura: un link por adjunto para abrirlo, sin opciones de edición. */
    private void mostrarAdjuntos(List<ArchivoAdjunto> adjuntos) {
        adjuntosContenedor.getChildren().clear();
        if (adjuntos.isEmpty()) {
            Label sinAdjuntos = new Label("Sin archivos adjuntos");
            sinAdjuntos.getStyleClass().add("sin-adjuntos");
            adjuntosContenedor.getChildren().add(sinAdjuntos);
            return;
        }
        for (ArchivoAdjunto adjunto : adjuntos) {
            Hyperlink link = new Hyperlink(adjunto.getNombreOriginal());
            link.getStyleClass().add("adjunto-link");
            boolean enNavegador = TipoDeArchivo.de(adjunto.getNombreOriginal())
                    .map(TipoDeArchivo::seAbreEnNavegador)
                    .orElse(false);
            link.setTooltip(new Tooltip(enNavegador
                    ? "Se abre en el navegador"
                    : "Se abre con el programa instalado en la computadora"));
            link.setOnAction(evento -> abrirAdjunto(adjunto));
            adjuntosContenedor.getChildren().add(link);
        }
    }

    private void abrirAdjunto(ArchivoAdjunto adjunto) {
        Path archivo;
        try {
            archivo = archivoAdjuntoService.rutaDe(adjunto);
        } catch (IllegalArgumentException e) {
            log.error("Ruta de adjunto inválida. id={}", adjunto.getId(), e);
            AlertClass.mostrarMensaje("Archivo no encontrado",
                    "No se encontró el archivo " + adjunto.getNombreOriginal() + ".");
            return;
        }
        if (!Files.isRegularFile(archivo)) {
            log.error("No existe la copia del adjunto. id={} ruta={}", adjunto.getId(), archivo);
            AlertClass.mostrarMensaje("Archivo no encontrado",
                    "No se encontró el archivo " + adjunto.getNombreOriginal()
                            + ".\nPuede haber sido borrado de la carpeta de adjuntos.");
            return;
        }

        // Abrir un programa puede tardar: se hace fuera del hilo de la pantalla.
        Thread hilo = new Thread(() -> {
            try {
                abridorDeArchivos.abrir(archivo);
            } catch (IOException | RuntimeException e) {
                log.error("No se pudo abrir el adjunto {}", archivo, e);
                Platform.runLater(() -> AlertClass.mostrarMensaje(
                        "No se pudo abrir el archivo",
                        "No se pudo abrir " + adjunto.getNombreOriginal() + ".\n" + e.getMessage()
                ));
            }
        }, "abrir-adjunto");
        hilo.setDaemon(true);
        hilo.start();
    }

    @FXML
    private void volver() {
        try {
            FXMLLoader loader = new FXMLLoader(
                    getClass().getResource("/Vistas/InformacionPaciente.fxml")
            );

            loader.setControllerFactory(applicationContext::getBean);

            Parent informacionPaciente = loader.load();

            InformacionPacienteController controller = loader.getController();
            controller.setPaciente(paciente);

            Stage ventanaActual = (Stage) datosDeConsultaValor
                    .getScene()
                    .getWindow();

            Ventanas.mostrar(ventanaActual, informacionPaciente, "Información del paciente");

        } catch (IOException e) {
            log.error("No se pudo volver a la información del paciente", e);
        }
    }

    private String textoOVacio(String valor) {
        return valor == null ? "" : valor;
    }

    private String formatearValor(Double valor) {
        if (valor == null) {
            return "";
        }
        return BigDecimal.valueOf(valor).stripTrailingZeros().toPlainString();
    }
}
