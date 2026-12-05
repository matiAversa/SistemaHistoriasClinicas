package com.example.SistemaHistoriasClinicas.Controllers;

import com.example.SistemaHistoriasClinicas.Models.Consulta;
import com.example.SistemaHistoriasClinicas.Models.Paciente;
import com.example.SistemaHistoriasClinicas.Models.ValorDatoLaboratorio;
import com.example.SistemaHistoriasClinicas.Soporte.Fx;
import com.example.SistemaHistoriasClinicas.Soporte.PruebaDeVista;
import javafx.scene.control.ComboBox;
import javafx.stage.Stage;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.util.Comparator;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class NuevaConsultaControllerTest extends PruebaDeVista {

    private Stage abrirNuevaConsulta(Paciente paciente) {
        return abrir("NuevaConsulta", NuevaConsultaController.class, c -> c.setPaciente(paciente));
    }

    private void agregarValorDeLaboratorio(Stage ventana, String nombreDato, String valor) {
        ComboBox<com.example.SistemaHistoriasClinicas.Models.DatoLaboratorio> combo =
                nodo(ventana, "datosLaboratorioCombo");
        Fx.ejecutar(() -> combo.getItems().stream()
                .filter(dato -> nombreDato.equals(dato.getNombre()))
                .findFirst()
                .ifPresent(combo.getSelectionModel()::select));
        escribir(ventana, "valorInput", valor);
        clic(ventana, "Confirmar");
    }

    private List<Consulta> consultasOrdenadas() {
        return consultaRepository.findAll().stream()
                .sorted(Comparator.comparing(Consulta::getId))
                .toList();
    }

    @Test
    void arrancaConTextoInicialSinDatos() {
        Stage ventana = abrirNuevaConsulta(crearPaciente("30111222"));

        assertThat(texto(ventana, "datosDeConsultaInput")).isEqualTo("Sin Datos");
        assertThat(texto(ventana, "diagnosticoInput")).isEqualTo("Sin Datos");
    }

    @Test
    void noGuardaSiFaltanDatosODiagnostico() {
        Stage ventana = abrirNuevaConsulta(crearPaciente("30111222"));
        escribir(ventana, "diagnosticoInput", "   ");

        clic(ventana, "Aceptar");

        assertThat(ultimaAlerta().titulo()).isEqualTo("Campos incompletos");
        assertThat(consultaRepository.count()).isZero();
    }

    @Test
    void noGuardaSinPaciente() {
        Stage ventana = abrirNuevaConsulta(null);

        clic(ventana, "Aceptar");

        assertThat(ultimaAlerta().titulo()).isEqualTo("Paciente no disponible");
        assertThat(consultaRepository.count()).isZero();
    }

    @Test
    void guardaLaConsultaConFechaDeHoyYVuelveALaFichaDelPaciente() {
        Paciente paciente = crearPaciente("30111222");
        Stage ventana = abrirNuevaConsulta(paciente);
        escribir(ventana, "datosDeConsultaInput", "  Dolor de cabeza  ");
        escribir(ventana, "diagnosticoInput", "Migraña");

        clic(ventana, "Aceptar");

        assertThat(alertas).isEmpty();
        Consulta guardada = consultaRepository.findAll().get(0);
        assertThat(guardada.getDatosDeConsulta()).isEqualTo("Dolor de cabeza");
        assertThat(guardada.getDiagnostico()).isEqualTo("Migraña");
        assertThat(guardada.getFecha()).isEqualTo(LocalDate.now());
        assertThat(guardada.getPaciente().getId()).isEqualTo(paciente.getId());

        assertThat(titulo(ventana)).isEqualTo("Información del paciente");
        assertThat(filas(ventana, "consultasLista")).hasSize(1);
    }

    @Test
    void conservaLosTextosAlIrYVolverDeDatosDeLaboratorio() {
        Stage ventana = abrirNuevaConsulta(crearPaciente("30111222"));
        escribir(ventana, "datosDeConsultaInput", "Control anual");
        escribir(ventana, "diagnosticoInput", "Sano");

        clic(ventana, "Datos de laboratorio");
        assertThat(titulo(ventana)).isEqualTo("Datos de laboratorio");
        agregarValorDeLaboratorio(ventana, "Hemoglobina", "13.5");
        clic(ventana, "Volver a la consulta");

        assertThat(titulo(ventana)).isEqualTo("Nueva consulta");
        assertThat(texto(ventana, "datosDeConsultaInput")).isEqualTo("Control anual");
        assertThat(texto(ventana, "diagnosticoInput")).isEqualTo("Sano");

        clic(ventana, "Aceptar");

        Consulta guardada = consultaRepository.findAll().get(0);
        List<ValorDatoLaboratorio> valores = valorDatoLaboratorioRepository.findByConsultaId(guardada.getId());
        assertThat(valores).extracting(v -> v.getDatoLaboratorio().getNombre()).containsExactly("Hemoglobina");
        assertThat(valores).extracting(ValorDatoLaboratorio::getValor).containsExactly(13.5);
    }

    @Test
    void conservaTextosYValoresAlEditarLaInformacionDelPaciente() {
        Stage ventana = abrirNuevaConsulta(crearPaciente("30111222"));
        escribir(ventana, "datosDeConsultaInput", "Control");
        escribir(ventana, "diagnosticoInput", "Hipertensión");
        clic(ventana, "Datos de laboratorio");
        agregarValorDeLaboratorio(ventana, "Urea", "40");
        clic(ventana, "Volver a la consulta");

        clic(ventana, "Editar medicación y actividad física");
        assertThat(titulo(ventana)).isEqualTo("Editar información del paciente");
        clic(ventana, "Volver a la consulta");

        assertThat(texto(ventana, "datosDeConsultaInput")).isEqualTo("Control");
        assertThat(texto(ventana, "diagnosticoInput")).isEqualTo("Hipertensión");
        clic(ventana, "Aceptar");
        Consulta guardada = consultaRepository.findAll().get(0);
        assertThat(valorDatoLaboratorioRepository.findByConsultaId(guardada.getId())).hasSize(1);
    }

    /**
     * Regresión: los valores de laboratorio de una consulta ya guardada no deben
     * pasar a la siguiente consulta (ni del mismo paciente ni de otro).
     */
    @Test
    void losValoresDeLaboratorioNoPasanALaConsultaSiguiente() {
        Paciente paciente = crearPaciente("30111222");
        Stage ventana = abrirNuevaConsulta(paciente);
        clic(ventana, "Datos de laboratorio");
        agregarValorDeLaboratorio(ventana, "Hemoglobina", "13.5");
        clic(ventana, "Volver a la consulta");
        clic(ventana, "Aceptar");

        // Desde la ficha del paciente se abre otra consulta y se acepta sin laboratorio.
        clic(ventana, "Nueva Consulta");
        assertThat(texto(ventana, "datosDeConsultaInput")).isEqualTo("Sin Datos");
        clic(ventana, "Datos de laboratorio");
        assertThat(filas(ventana, "valoresLista")).isEmpty();
        clic(ventana, "Volver a la consulta");
        clic(ventana, "Aceptar");

        List<Consulta> consultas = consultasOrdenadas();
        assertThat(consultas).hasSize(2);
        assertThat(valorDatoLaboratorioRepository.findByConsultaId(consultas.get(0).getId()))
                .extracting(v -> v.getDatoLaboratorio().getNombre())
                .containsExactly("Hemoglobina");
        assertThat(valorDatoLaboratorioRepository.findByConsultaId(consultas.get(1).getId())).isEmpty();
        assertThat(valorDatoLaboratorioRepository.count()).isEqualTo(1);
    }

    @Test
    void losValoresDeLaboratorioNoPasanAOtroPaciente() {
        Paciente primero = crearPaciente("Ana", "Gómez", "30111222");
        Paciente segundo = crearPaciente("Luis", "Díaz", "40111222");

        Stage primeraVentana = abrirNuevaConsulta(primero);
        clic(primeraVentana, "Datos de laboratorio");
        agregarValorDeLaboratorio(primeraVentana, "Colesterol", "190");
        clic(primeraVentana, "Volver a la consulta");
        clic(primeraVentana, "Aceptar");

        Stage segundaVentana = abrirNuevaConsulta(segundo);
        clic(segundaVentana, "Aceptar");

        List<Consulta> consultas = consultasOrdenadas();
        assertThat(consultas).hasSize(2);
        assertThat(valorDatoLaboratorioRepository.findByConsultaId(consultas.get(0).getId())).hasSize(1);
        assertThat(valorDatoLaboratorioRepository.findByConsultaId(consultas.get(1).getId())).isEmpty();
    }
}
