package com.example.SistemaHistoriasClinicas.Services;

import com.example.SistemaHistoriasClinicas.Models.Consulta;
import com.example.SistemaHistoriasClinicas.Models.Paciente;
import com.example.SistemaHistoriasClinicas.Models.ValorDatoLaboratorio;
import com.example.SistemaHistoriasClinicas.Soporte.PruebaConBaseDeDatos;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class ConsultaServiceTest extends PruebaConBaseDeDatos {

    @Test
    void guardaLaConsultaConSusValoresDeLaboratorio() {
        Paciente paciente = crearPaciente("30111222");

        Consulta guardada = crearConsulta(paciente, LocalDate.of(2026, 3, 1), "Control", "Sano",
                valor("Hemoglobina", 13.5), valor("Urea", 40));

        assertThat(guardada.getId()).isNotNull();
        assertThat(valorDatoLaboratorioRepository.findByConsultaId(guardada.getId()))
                .extracting(v -> v.getDatoLaboratorio().getNombre(), ValorDatoLaboratorio::getValor)
                .containsExactly(
                        org.assertj.core.groups.Tuple.tuple("Hemoglobina", 13.5),
                        org.assertj.core.groups.Tuple.tuple("Urea", 40.0));
    }

    @Test
    void aceptaConsultaSinValoresDeLaboratorio() {
        Paciente paciente = crearPaciente("30111222");

        Consulta guardada = consultaService.almacenarNuevaConsulta(
                new Consulta(paciente, "Control", LocalDate.now(), "Sano"), null);

        assertThat(consultaRepository.count()).isEqualTo(1);
        assertThat(valorDatoLaboratorioRepository.findByConsultaId(guardada.getId())).isEmpty();
    }

    @Test
    void rechazaConsultaDePacienteInexistente() {
        Paciente fantasma = new Paciente();
        fantasma.setId(9999);

        assertThatThrownBy(() -> consultaService.almacenarNuevaConsulta(
                new Consulta(fantasma, "x", LocalDate.now(), "y"), List.of()))
                .isInstanceOf(IllegalArgumentException.class);
        assertThat(consultaRepository.count()).isZero();
    }

    @Test
    void rechazaValoresQueYaPertenecenAOtraConsultaSinModificarNada() {
        Paciente paciente = crearPaciente("30111222");
        ValorDatoLaboratorio hemoglobina = valor("Hemoglobina", 13.5);
        Consulta primera = crearConsulta(paciente, LocalDate.of(2026, 1, 1), "A", "A", hemoglobina);

        assertThatThrownBy(() -> crearConsulta(paciente, LocalDate.of(2026, 2, 1), "B", "B", hemoglobina))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("otra consulta");

        assertThat(consultaRepository.count()).isEqualTo(1);
        assertThat(valorDatoLaboratorioRepository.findByConsultaId(primera.getId())).hasSize(1);
    }

    @Test
    void rechazaElMismoDatoDosVecesEnUnaConsulta() {
        Paciente paciente = crearPaciente("30111222");

        assertThatThrownBy(() -> crearConsulta(paciente, LocalDate.now(), "x", "y",
                valor("Urea", 40), valor("Urea", 41)))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("más de una vez");

        assertThat(consultaRepository.count()).isZero();
        assertThat(valorDatoLaboratorioRepository.count()).isZero();
    }

    @Test
    void siFallaUnValorNoQuedaLaConsultaAMedioGuardar() {
        Paciente paciente = crearPaciente("30111222");
        ValorDatoLaboratorio sinDato = new ValorDatoLaboratorio();
        sinDato.setValor(1.0);

        // La consulta y el primer valor se guardan antes de que falle el segundo:
        // la transacción tiene que deshacer todo.
        assertThatThrownBy(() -> crearConsulta(paciente, LocalDate.now(), "x", "y",
                valor("Urea", 40), sinDato))
                .isInstanceOf(RuntimeException.class);

        assertThat(consultaRepository.count()).isZero();
        assertThat(valorDatoLaboratorioRepository.count()).isZero();
    }
}
