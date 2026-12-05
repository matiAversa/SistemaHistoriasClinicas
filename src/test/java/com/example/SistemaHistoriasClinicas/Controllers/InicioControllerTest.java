package com.example.SistemaHistoriasClinicas.Controllers;

import com.example.SistemaHistoriasClinicas.Models.Paciente;
import com.example.SistemaHistoriasClinicas.Soporte.PruebaDeVista;
import javafx.scene.control.Alert;
import javafx.stage.Stage;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;

import static org.assertj.core.api.Assertions.assertThat;

class InicioControllerTest extends PruebaDeVista {

    @Test
    void elCampoDeDocumentoSoloAceptaNumeros() {
        Stage ventana = abrir("Inicio");

        escribir(ventana, "documentoInput", "30a11");
        assertThat(texto(ventana, "documentoInput")).isEmpty();

        escribir(ventana, "documentoInput", "30111222");
        assertThat(texto(ventana, "documentoInput")).isEqualTo("30111222");
    }

    @Test
    void pideUnDniSiElCampoEstaVacio() {
        Stage ventana = abrir("Inicio");

        clic(ventana, "Buscar");

        assertThat(ultimaAlerta().tipo()).isEqualTo(Alert.AlertType.WARNING);
        assertThat(ultimaAlerta().titulo()).isEqualTo("DNI requerido");
    }

    @Test
    void avisaSiElPacienteNoExiste() {
        Stage ventana = abrir("Inicio");
        escribir(ventana, "documentoInput", "30111222");

        clic(ventana, "Buscar");

        assertThat(ultimaAlerta().titulo()).isEqualTo("Paciente no encontrado");
        assertThat(ultimaAlerta().mensaje()).contains("30111222");
        assertThat(titulo(ventana)).isNull();
    }

    @Test
    void avisaSiElDniNoEntraEnUnNumero() {
        Stage ventana = abrir("Inicio");
        escribir(ventana, "documentoInput", "99999999999");

        clic(ventana, "Buscar");

        assertThat(ultimaAlerta().titulo()).isEqualTo("DNI inválido");
    }

    @Test
    void noAbreLaFichaSiHayDocumentosDuplicados() {
        pacienteRepository.save(new Paciente("A", "A", "1", "30111222", "X", LocalDate.of(2000, 1, 1), "", ""));
        pacienteRepository.save(new Paciente("B", "B", "1", "30111222", "Y", LocalDate.of(2000, 1, 1), "", ""));
        Stage ventana = abrir("Inicio");
        escribir(ventana, "documentoInput", "30111222");

        clic(ventana, "Buscar");

        assertThat(ultimaAlerta().titulo()).isEqualTo("Documento duplicado");
        assertThat(titulo(ventana)).isNull();
    }

    @Test
    void abreLaFichaDelPacienteEncontrado() {
        crearPaciente("Ana", "Gómez", "30111222");
        Stage ventana = abrir("Inicio");
        escribir(ventana, "documentoInput", "30111222");

        clic(ventana, "Buscar");

        assertThat(alertas).isEmpty();
        assertThat(titulo(ventana)).isEqualTo("Información del paciente");
        assertThat(texto(ventana, "nombreValor")).isEqualTo("Ana");
        assertThat(texto(ventana, "apellidoValor")).isEqualTo("Gómez");
    }

    @Test
    void abreElFormularioDeNuevoPaciente() {
        Stage ventana = abrir("Inicio");

        clic(ventana, "Nuevo paciente");

        assertThat(titulo(ventana)).isEqualTo("Nuevo paciente");
        assertThat(texto(ventana, "nombreInput")).isEmpty();
    }
}
