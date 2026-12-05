package com.example.SistemaHistoriasClinicas.Controllers;

import com.example.SistemaHistoriasClinicas.Models.Paciente;
import com.example.SistemaHistoriasClinicas.Soporte.PruebaDeVista;
import javafx.stage.Stage;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class EditarInformacionPacienteControllerTest extends PruebaDeVista {

    private Stage abrirEdicion(Paciente paciente) {
        return abrir("EditarInformacionPaciente", EditarInformacionPacienteController.class,
                c -> c.preparar(paciente, "Datos previos", "Diagnóstico previo", List.of(), List.of()));
    }

    @Test
    void muestraLaMedicacionYActividadActuales() {
        Stage ventana = abrirEdicion(crearPaciente("30111222"));

        assertThat(texto(ventana, "medicacionInput")).isEqualTo("Enalapril 10mg");
        assertThat(texto(ventana, "actividadFisicaInput")).isEqualTo("Camina 30 minutos");
    }

    @Test
    void guardaLosCambiosYVuelveALaConsulta() {
        Paciente paciente = crearPaciente("30111222");
        Stage ventana = abrirEdicion(paciente);
        escribir(ventana, "medicacionInput", "  Losartán 50mg ");
        escribir(ventana, "actividadFisicaInput", "Natación");

        clic(ventana, "Guardar");

        Paciente actualizado = pacienteRepository.findById(paciente.getId()).orElseThrow();
        assertThat(actualizado.getMedicacion()).isEqualTo("Losartán 50mg");
        assertThat(actualizado.getActFisica()).isEqualTo("Natación");
        assertThat(paciente.getMedicacion()).isEqualTo("Losartán 50mg");

        assertThat(titulo(ventana)).isEqualTo("Nueva consulta");
        assertThat(texto(ventana, "datosDeConsultaInput")).isEqualTo("Datos previos");
        assertThat(texto(ventana, "diagnosticoInput")).isEqualTo("Diagnóstico previo");
    }

    @Test
    void volverNoGuardaLosCambios() {
        Paciente paciente = crearPaciente("30111222");
        Stage ventana = abrirEdicion(paciente);
        escribir(ventana, "medicacionInput", "Otra");

        clic(ventana, "Volver a la consulta");

        assertThat(pacienteRepository.findById(paciente.getId()).orElseThrow().getMedicacion())
                .isEqualTo("Enalapril 10mg");
        assertThat(titulo(ventana)).isEqualTo("Nueva consulta");
    }

    @Test
    void noGuardaSinPaciente() {
        Stage ventana = abrir("EditarInformacionPaciente");

        clic(ventana, "Guardar");

        assertThat(ultimaAlerta().titulo()).isEqualTo("Paciente no disponible");
    }

    @Test
    void limitaLosTextosA9999Caracteres() {
        Stage ventana = abrirEdicion(crearPaciente("30111222"));

        escribir(ventana, "medicacionInput", "x".repeat(10000));

        assertThat(texto(ventana, "medicacionInput")).isEqualTo("Enalapril 10mg");
    }
}
