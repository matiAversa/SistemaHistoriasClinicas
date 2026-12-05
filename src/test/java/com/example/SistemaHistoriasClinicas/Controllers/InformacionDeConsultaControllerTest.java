package com.example.SistemaHistoriasClinicas.Controllers;

import com.example.SistemaHistoriasClinicas.Models.Consulta;
import com.example.SistemaHistoriasClinicas.Models.Paciente;
import com.example.SistemaHistoriasClinicas.Soporte.PruebaDeVista;
import javafx.stage.Stage;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;

import static org.assertj.core.api.Assertions.assertThat;

class InformacionDeConsultaControllerTest extends PruebaDeVista {

    @Test
    void muestraLaConsultaYSusValoresFormateados() {
        Paciente paciente = crearPaciente("30111222");
        Consulta consulta = crearConsulta(paciente, LocalDate.of(2026, 2, 15), "Tos seca", "Bronquitis",
                valor("Urea", 40.0), valor("Hemoglobina", 13.50), valor("Colesterol", 0.125));

        Stage ventana = abrir("InformacionDeConsulta", InformacionDeConsultaController.class,
                c -> c.setConsulta(consulta, paciente));

        assertThat(texto(ventana, "datosDeConsultaValor")).isEqualTo("Tos seca");
        assertThat(texto(ventana, "diagnosticoValor")).isEqualTo("Bronquitis");
        assertThat(filas(ventana, "valoresLista"))
                .containsExactly("Colesterol: 0.125", "Hemoglobina: 13.5", "Urea: 40");
    }

    @Test
    void unaConsultaSinLaboratorioMuestraLaListaVacia() {
        Paciente paciente = crearPaciente("30111222");
        Consulta consulta = crearConsulta(paciente, LocalDate.now(), "x", "y");

        Stage ventana = abrir("InformacionDeConsulta", InformacionDeConsultaController.class,
                c -> c.setConsulta(consulta, paciente));

        assertThat(filas(ventana, "valoresLista")).isEmpty();
    }

    @Test
    void vuelveALaFichaDelPaciente() {
        Paciente paciente = crearPaciente("Ana", "Gómez", "30111222");
        Consulta consulta = crearConsulta(paciente, LocalDate.now(), "x", "y");

        Stage ventana = abrir("InformacionDeConsulta", InformacionDeConsultaController.class,
                c -> c.setConsulta(consulta, recargarPaciente("30111222")));
        clic(ventana, "Volver");

        assertThat(titulo(ventana)).isEqualTo("Información del paciente");
        assertThat(texto(ventana, "nombreValor")).isEqualTo("Ana");
        assertThat(filas(ventana, "consultasLista")).hasSize(1);
    }
}
