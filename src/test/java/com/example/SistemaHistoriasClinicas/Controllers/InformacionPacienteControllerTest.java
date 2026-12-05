package com.example.SistemaHistoriasClinicas.Controllers;

import com.example.SistemaHistoriasClinicas.Models.Paciente;
import com.example.SistemaHistoriasClinicas.Soporte.PruebaDeVista;
import javafx.stage.Stage;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;

import static org.assertj.core.api.Assertions.assertThat;

class InformacionPacienteControllerTest extends PruebaDeVista {

    private Stage abrirFicha(Paciente paciente) {
        return abrir("InformacionPaciente", InformacionPacienteController.class, c -> c.setPaciente(paciente));
    }

    @Test
    void muestraLosDatosDelPaciente() {
        Stage ventana = abrirFicha(crearPaciente("Ana", "Gómez", "30111222"));

        assertThat(texto(ventana, "nombreValor")).isEqualTo("Ana");
        assertThat(texto(ventana, "apellidoValor")).isEqualTo("Gómez");
        assertThat(texto(ventana, "telefonoValor")).isEqualTo("1155556666");
        assertThat(texto(ventana, "documentoValor")).isEqualTo("30111222");
        assertThat(texto(ventana, "afiliadoValor")).isEqualTo("AF-30111222");
        assertThat(texto(ventana, "fechaNacimientoValor")).isEqualTo("17/5/1980");
        assertThat(texto(ventana, "medicacionValor")).isEqualTo("Enalapril 10mg");
        assertThat(texto(ventana, "actividadFisicaValor")).isEqualTo("Camina 30 minutos");
    }

    @Test
    void muestraVaciosLosDatosQueFaltan() {
        Paciente incompleto = new Paciente();
        incompleto.setNombre("Ana");

        Stage ventana = abrirFicha(incompleto);

        assertThat(texto(ventana, "apellidoValor")).isEmpty();
        assertThat(texto(ventana, "fechaNacimientoValor")).isEmpty();
        assertThat(filas(ventana, "consultasLista")).isEmpty();
    }

    @Test
    void listaLasConsultasDeLaMasNuevaALaMasVieja() {
        Paciente paciente = crearPaciente("30111222");
        crearConsulta(paciente, LocalDate.of(2025, 6, 1), "a", "a");
        crearConsulta(paciente, LocalDate.of(2026, 2, 15), "b", "b");
        crearConsulta(paciente, LocalDate.of(2024, 12, 31), "c", "c");

        Stage ventana = abrirFicha(recargarPaciente("30111222"));

        assertThat(filas(ventana, "consultasLista"))
                .containsExactly("15/02/2026", "01/06/2025", "31/12/2024");
    }

    @Test
    void alHacerClicEnUnaConsultaLaMuestra() {
        Paciente paciente = crearPaciente("30111222");
        crearConsulta(paciente, LocalDate.of(2026, 2, 15), "Tos seca", "Bronquitis", valor("Hemoglobina", 14));

        Stage ventana = abrirFicha(recargarPaciente("30111222"));
        clicEnFila(ventana, "consultasLista", "15/02/2026");

        assertThat(titulo(ventana)).isEqualTo("Información de la consulta");
        assertThat(texto(ventana, "datosDeConsultaValor")).isEqualTo("Tos seca");
        assertThat(texto(ventana, "diagnosticoValor")).isEqualTo("Bronquitis");
    }

    @Test
    void abreUnaNuevaConsultaParaElPaciente() {
        Stage ventana = abrirFicha(crearPaciente("30111222"));

        clic(ventana, "Nueva Consulta");

        assertThat(titulo(ventana)).isEqualTo("Nueva consulta");
    }

    @Test
    void vuelveAlInicio() {
        Stage ventana = abrirFicha(crearPaciente("30111222"));

        clic(ventana, "Volver al inicio");

        assertThat(titulo(ventana)).isEqualTo("Sistema de Historias Clínicas");
        assertThat(texto(ventana, "documentoInput")).isEmpty();
    }
}
