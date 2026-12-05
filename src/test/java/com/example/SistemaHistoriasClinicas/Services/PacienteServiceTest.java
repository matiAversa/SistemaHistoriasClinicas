package com.example.SistemaHistoriasClinicas.Services;

import com.example.SistemaHistoriasClinicas.Models.Paciente;
import com.example.SistemaHistoriasClinicas.Soporte.PruebaConBaseDeDatos;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class PacienteServiceTest extends PruebaConBaseDeDatos {

    @Test
    void almacenaUnPacienteYLeAsignaId() {
        Paciente paciente = new Paciente("Ana", "Gómez", "111", "30111222", "AF1",
                LocalDate.of(1990, 1, 2), "Ninguna", "Yoga");

        Paciente guardado = pacienteService.almacenarNuevoPaciente(paciente);

        assertThat(guardado.getId()).isNotNull();
        assertThat(pacienteRepository.count()).isEqualTo(1);
    }

    @Test
    void buscaPorDocumentoConSusConsultasCargadas() {
        Paciente paciente = crearPaciente("30111222");
        crearConsulta(paciente, LocalDate.of(2026, 1, 10), "Fiebre", "Gripe");
        crearConsulta(paciente, LocalDate.of(2026, 2, 10), "Control", "Sano");

        List<Paciente> encontrados = pacienteService.buscarPorDocumento("30111222");

        assertThat(encontrados).hasSize(1);
        // Se accede fuera de la transacción: no debe tirar LazyInitializationException.
        assertThat(encontrados.get(0).getConsultas())
                .extracting(c -> c.getDiagnostico())
                .containsExactlyInAnyOrder("Gripe", "Sano");
    }

    @Test
    void buscarUnDocumentoInexistenteDevuelveListaVacia() {
        crearPaciente("30111222");

        assertThat(pacienteService.buscarPorDocumento("99999999")).isEmpty();
    }

    @Test
    void buscarPorDocumentoDevuelveTodosLosDuplicados() {
        pacienteRepository.save(new Paciente("A", "A", "1", "30111222", "X", LocalDate.of(2000, 1, 1), "", ""));
        pacienteRepository.save(new Paciente("B", "B", "1", "30111222", "Y", LocalDate.of(2000, 1, 1), "", ""));

        assertThat(pacienteService.buscarPorDocumento("30111222")).hasSize(2);
    }

    @Test
    void informaSiExisteElDocumento() {
        crearPaciente("30111222");

        assertThat(pacienteService.existeDocumento("30111222")).isTrue();
        assertThat(pacienteService.existeDocumento("30111223")).isFalse();
    }

    @Test
    void actualizaMedicacionYActividadFisica() {
        Paciente paciente = crearPaciente("30111222");

        pacienteService.actualizarMedicacionYActividad(paciente.getId(), "Losartán 50mg", "Natación");

        Paciente actualizado = pacienteRepository.findById(paciente.getId()).orElseThrow();
        assertThat(actualizado.getMedicacion()).isEqualTo("Losartán 50mg");
        assertThat(actualizado.getActFisica()).isEqualTo("Natación");
        assertThat(actualizado.getNombre()).isEqualTo("Juan");
    }

    @Test
    void actualizarUnPacienteInexistenteFalla() {
        assertThatThrownBy(() -> pacienteService.actualizarMedicacionYActividad(12345, "x", "y"))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("No existe el paciente");
    }

    @Test
    void guardaTextosLargosDeMedicacion() {
        String largo = "m".repeat(9999);
        Paciente paciente = crearPaciente("30111222");

        pacienteService.actualizarMedicacionYActividad(paciente.getId(), largo, largo);

        assertThat(pacienteRepository.findById(paciente.getId()).orElseThrow().getMedicacion()).hasSize(9999);
    }
}
