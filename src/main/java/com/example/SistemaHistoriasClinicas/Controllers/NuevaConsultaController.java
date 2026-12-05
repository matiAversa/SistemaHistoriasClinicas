package com.example.SistemaHistoriasClinicas.Controllers;

import com.example.SistemaHistoriasClinicas.Adjuntos.SelectorDeArchivos;
import com.example.SistemaHistoriasClinicas.Adjuntos.TipoDeArchivo;
import com.example.SistemaHistoriasClinicas.Alertas.AlertClass;
import com.example.SistemaHistoriasClinicas.Models.Consulta;
import com.example.SistemaHistoriasClinicas.Models.Paciente;
import com.example.SistemaHistoriasClinicas.Models.ValorDatoLaboratorio;
import com.example.SistemaHistoriasClinicas.Services.ConsultaService;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.geometry.Pos;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.ListCell;
import javafx.scene.control.ListView;
import javafx.scene.control.TextArea;
import javafx.scene.control.TextFormatter;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.stage.Stage;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.config.ConfigurableBeanFactory;
import org.springframework.context.ApplicationContext;
import org.springframework.context.annotation.Scope;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Path;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

/**
 * Prototype: cada vez que se carga la vista se crea un controlador nuevo, así no
 * queda estado (paciente, valores de laboratorio, etc.) de una pantalla anterior.
 */
@Component
@Scope(ConfigurableBeanFactory.SCOPE_PROTOTYPE)
public class NuevaConsultaController {

    private static final Logger log = LoggerFactory.getLogger(NuevaConsultaController.class);
    private static final int MAXIMO_CARACTERES_TEXTO = 9999;
    private static final String TEXTO_INICIAL = "Sin Datos";

    private final ConsultaService consultaService;
    private final SelectorDeArchivos selectorDeArchivos;
    private final ApplicationContext applicationContext;
    private Paciente paciente;
    private List<ValorDatoLaboratorio> valoresLaboratorio = new ArrayList<>();
    private List<Path> adjuntos = new ArrayList<>();

    @FXML
    private TextArea datosDeConsultaInput;

    @FXML
    private TextArea diagnosticoInput;

    @FXML
    private ListView<Path> adjuntosLista;

    public NuevaConsultaController(
            ConsultaService consultaService,
            SelectorDeArchivos selectorDeArchivos,
            ApplicationContext applicationContext) {
        this.consultaService = consultaService;
        this.selectorDeArchivos = selectorDeArchivos;
        this.applicationContext = applicationContext;
    }

    @FXML
    private void initialize() {
        configurarLimiteDeCaracteres(datosDeConsultaInput);
        configurarLimiteDeCaracteres(diagnosticoInput);
        datosDeConsultaInput.setText(TEXTO_INICIAL);
        diagnosticoInput.setText(TEXTO_INICIAL);

        adjuntosLista.setPlaceholder(new Label("Sin archivos adjuntos"));
        adjuntosLista.setCellFactory(lista -> new ListCell<>() {
            private final Label nombre = new Label();
            private final Button quitar = new Button("Quitar");
            private final HBox fila = new HBox(10, nombre, quitar);

            {
                nombre.setMaxWidth(Double.MAX_VALUE);
                HBox.setHgrow(nombre, Priority.ALWAYS);
                quitar.getStyleClass().add("boton-quitar");
                fila.setAlignment(Pos.CENTER_LEFT);
                quitar.setOnAction(evento -> quitarAdjunto(getItem()));
            }

            @Override
            protected void updateItem(Path archivo, boolean empty) {
                super.updateItem(archivo, empty);
                if (empty || archivo == null) {
                    setText(null);
                    setGraphic(null);
                    return;
                }
                nombre.setText(archivo.getFileName().toString());
                setText(null);
                setGraphic(fila);
            }
        });
    }

    public void setTextosConsulta(String datosDeConsulta, String diagnostico) {
        datosDeConsultaInput.setText(datosDeConsulta);
        diagnosticoInput.setText(diagnostico);
    }

    public void setPaciente(Paciente paciente) {
        this.paciente = paciente;
    }

    public void setValoresLaboratorio(List<ValorDatoLaboratorio> valoresLaboratorio) {
        this.valoresLaboratorio = valoresLaboratorio == null
                ? new ArrayList<>()
                : valoresLaboratorio;
    }

    public void setAdjuntos(List<Path> adjuntos) {
        this.adjuntos = adjuntos == null ? new ArrayList<>() : adjuntos;
        adjuntosLista.getItems().setAll(this.adjuntos);
    }

    @FXML
    private void adjuntarArchivos() {
        List<Path> elegidos = selectorDeArchivos.elegirAdjuntos(datosDeConsultaInput.getScene().getWindow());

        List<String> noPermitidos = new ArrayList<>();
        List<String> repetidos = new ArrayList<>();
        for (Path elegido : elegidos) {
            Path archivo = elegido.toAbsolutePath().normalize();
            if (!TipoDeArchivo.esPermitido(archivo)) {
                noPermitidos.add(archivo.getFileName().toString());
            } else if (adjuntos.contains(archivo)) {
                repetidos.add(archivo.getFileName().toString());
            } else {
                adjuntos.add(archivo);
            }
        }
        adjuntosLista.getItems().setAll(adjuntos);

        if (!noPermitidos.isEmpty()) {
            AlertClass.mostrarMensaje(
                    "Archivo no permitido",
                    "No se adjuntó: " + String.join(", ", noPermitidos)
                            + ".\nSolo se permiten: " + TipoDeArchivo.extensionesPermitidas() + "."
            );
        }
        if (!repetidos.isEmpty()) {
            AlertClass.mostrarMensaje(
                    "Archivo repetido",
                    "Ya estaba adjuntado: " + String.join(", ", repetidos) + "."
            );
        }
    }

    private void quitarAdjunto(Path archivo) {
        if (archivo == null) {
            return;
        }
        adjuntos.remove(archivo);
        adjuntosLista.getItems().setAll(adjuntos);
    }

    @FXML
    private void aceptarConsulta() {
        if (paciente == null || paciente.getId() == null) {
            AlertClass.mostrarMensaje(
                    "Paciente no disponible",
                    "No hay un paciente asociado para registrar la consulta."
            );
            return;
        }

        if (datosDeConsultaInput.getText().isBlank() || diagnosticoInput.getText().isBlank()) {
            AlertClass.mostrarMensaje(
                    "Campos incompletos",
                    "Completá los datos de la consulta y el diagnóstico."
            );
            return;
        }

        Consulta consulta = new Consulta(
                paciente,
                datosDeConsultaInput.getText().trim(),
                LocalDate.now(),
                diagnosticoInput.getText().trim()
        );

        Consulta guardada;
        try {
            guardada = consultaService.almacenarNuevaConsulta(consulta, valoresLaboratorio, adjuntos);
        } catch (IllegalArgumentException | UncheckedIOException e) {
            // Por ejemplo, un adjunto que se borró o movió después de elegirlo.
            log.error("No se pudo guardar la consulta", e);
            AlertClass.mostrarMensaje(
                    "No se pudo guardar la consulta",
                    e.getMessage() + "\nRevisá los archivos adjuntos y volvé a intentar."
            );
            return;
        }
        guardada.setPaciente(paciente);

        if (paciente.getConsultas() == null) {
            paciente.setConsultas(new ArrayList<>());
        }
        paciente.getConsultas().add(guardada);

        volverAInformacionPaciente();
    }

    @FXML
    private void abrirValoresLaboratorio() {
        if (paciente == null || paciente.getId() == null) {
            AlertClass.mostrarMensaje(
                    "Paciente no disponible",
                    "No hay un paciente asociado para cargar datos de laboratorio."
            );
            return;
        }

        try {
            FXMLLoader loader = new FXMLLoader(
                    getClass().getResource("/Vistas/ValoresLaboratorio.fxml")
            );

            loader.setControllerFactory(applicationContext::getBean);

            Parent valoresLaboratorioVista = loader.load();

            ValoresLaboratorioController controller = loader.getController();
            controller.preparar(
                    paciente,
                    datosDeConsultaInput.getText(),
                    diagnosticoInput.getText(),
                    valoresLaboratorio,
                    adjuntos
            );

            Stage ventanaActual = (Stage) datosDeConsultaInput
                    .getScene()
                    .getWindow();

            Ventanas.mostrar(ventanaActual, valoresLaboratorioVista, "Datos de laboratorio");

        } catch (IOException e) {
            log.error("No se pudo abrir la pantalla de datos de laboratorio", e);
            AlertClass.mostrarMensaje(
                    "Error",
                    "No se pudo abrir la pantalla de datos de laboratorio."
            );
        }
    }

    @FXML
    private void editarInformacionPaciente() {
        if (paciente == null || paciente.getId() == null) {
            AlertClass.mostrarMensaje(
                    "Paciente no disponible",
                    "No hay un paciente asociado para editar."
            );
            return;
        }

        try {
            FXMLLoader loader = new FXMLLoader(
                    getClass().getResource("/Vistas/EditarInformacionPaciente.fxml")
            );

            loader.setControllerFactory(applicationContext::getBean);

            Parent editarInformacion = loader.load();

            EditarInformacionPacienteController controller = loader.getController();
            controller.preparar(
                    paciente,
                    datosDeConsultaInput.getText(),
                    diagnosticoInput.getText(),
                    valoresLaboratorio,
                    adjuntos
            );

            Stage ventanaActual = (Stage) datosDeConsultaInput
                    .getScene()
                    .getWindow();

            Ventanas.mostrar(ventanaActual, editarInformacion, "Editar información del paciente");

        } catch (IOException e) {
            log.error("No se pudo abrir la edición de la información del paciente", e);
            AlertClass.mostrarMensaje(
                    "Error",
                    "No se pudo abrir la edición de la información del paciente."
            );
        }
    }

    private void configurarLimiteDeCaracteres(TextArea campo) {
        campo.setTextFormatter(new TextFormatter<String>(change ->
                change.getControlNewText().length() <= MAXIMO_CARACTERES_TEXTO
                        ? change
                        : null
        ));
    }

    @FXML
    private void volverAInformacionPaciente() {
        try {
            FXMLLoader loader = new FXMLLoader(
                    getClass().getResource("/Vistas/InformacionPaciente.fxml")
            );

            loader.setControllerFactory(applicationContext::getBean);

            Parent informacionPaciente = loader.load();

            InformacionPacienteController controller = loader.getController();
            controller.setPaciente(paciente);

            Stage ventanaActual = (Stage) datosDeConsultaInput
                    .getScene()
                    .getWindow();

            Ventanas.mostrar(ventanaActual, informacionPaciente, "Información del paciente");

        } catch (IOException e) {
            log.error("No se pudo volver a la información del paciente", e);
            AlertClass.mostrarMensaje(
                    "Error",
                    "No se pudo volver a la información del paciente."
            );
        }
    }
}
