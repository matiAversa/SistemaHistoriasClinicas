package com.example.SistemaHistoriasClinicas.Models;

import org.junit.jupiter.api.Test;

import java.time.LocalDate;

import static org.assertj.core.api.Assertions.assertThat;

class PacienteTest {

    @Test
    void elConstructorSeparaLaFechaDeNacimientoEnDiaMesYAno() {
        Paciente paciente = new Paciente("Ana", "Gómez", "111", "30111222", "AF1",
                LocalDate.of(1985, 3, 7), "Ninguna", "Yoga");

        assertThat(paciente.getDia()).isEqualTo("7");
        assertThat(paciente.getMes()).isEqualTo("3");
        assertThat(paciente.getAno()).isEqualTo("1985");
    }

    @Test
    void elConstructorGuardaLosDemasDatos() {
        Paciente paciente = new Paciente("Ana", "Gómez", "111", "30111222", "AF1",
                LocalDate.of(1985, 3, 7), "Ninguna", "Yoga");

        assertThat(paciente.getNombre()).isEqualTo("Ana");
        assertThat(paciente.getApellido()).isEqualTo("Gómez");
        assertThat(paciente.getTelefono()).isEqualTo("111");
        assertThat(paciente.getDocumento()).isEqualTo("30111222");
        assertThat(paciente.getAfiliado()).isEqualTo("AF1");
        assertThat(paciente.getMedicacion()).isEqualTo("Ninguna");
        assertThat(paciente.getActFisica()).isEqualTo("Yoga");
        assertThat(paciente.getConsultas()).isEmpty();
    }
}
