package com.example.SistemaHistoriasClinicas.Controllers;

import com.example.SistemaHistoriasClinicas.Models.Paciente;
import com.example.SistemaHistoriasClinicas.Soporte.PruebaDeVista;
import javafx.stage.Stage;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.time.Period;

import static org.assertj.core.api.Assertions.assertThat;

class NuevoPacienteControllerTest extends PruebaDeVista {

    private Stage completarFormulario(String documento, String dia, String mes, String ano) {
        Stage ventana = abrir("NuevoPaciente");
        escribir(ventana, "nombreInput", " Ana ");
        escribir(ventana, "apellidoInput", "Gómez");
        escribir(ventana, "telefonoInput", "1155556666");
        escribir(ventana, "documentoInput", documento);
        escribir(ventana, "numeroAfiliadoInput", "AF-123");
        escribir(ventana, "diaInput", dia);
        escribir(ventana, "mesInput", mes);
        escribir(ventana, "anoInput", ano);
        escribir(ventana, "medicacionInput", "Enalapril");
        escribir(ventana, "actividadFisicaInput", "Caminata");
        return ventana;
    }

    @Test
    void guardaElPacienteYVuelveAlInicio() {
        Stage ventana = completarFormulario("30111222", "7", "3", "1985");

        clic(ventana, "Almacenar paciente");

        assertThat(alertas).isEmpty();
        Paciente guardado = recargarPaciente("30111222");
        assertThat(guardado.getNombre()).isEqualTo("Ana");
        assertThat(guardado.getAfiliado()).isEqualTo("AF-123");
        assertThat(guardado.getDia()).isEqualTo("7");
        assertThat(guardado.getMes()).isEqualTo("3");
        assertThat(guardado.getAno()).isEqualTo("1985");
        assertThat(guardado.getMedicacion()).isEqualTo("Enalapril");
        assertThat(guardado.getActFisica()).isEqualTo("Caminata");
        assertThat(titulo(ventana)).isEqualTo("Sistema de Historias Clínicas");
    }

    @Test
    void calculaLaEdadAlCompletarLaFecha() {
        Stage ventana = completarFormulario("30111222", "7", "3", "1985");

        int esperada = Period.between(LocalDate.of(1985, 3, 7), LocalDate.now()).getYears();
        assertThat(texto(ventana, "edadInput")).isEqualTo(String.valueOf(esperada));

        escribir(ventana, "anoInput", "");
        assertThat(texto(ventana, "edadInput")).isEmpty();
    }

    @Test
    void losCamposDeFechaSoloAceptanNumeros() {
        Stage ventana = abrir("NuevoPaciente");

        escribir(ventana, "diaInput", "1a");

        assertThat(texto(ventana, "diaInput")).isEmpty();
    }

    @Test
    void laEdadQuedaVaciaConUnaFechaQueNoExiste() {
        Stage ventana = completarFormulario("30111222", "31", "2", "1985");

        assertThat(texto(ventana, "edadInput")).isEmpty();
    }

    @Test
    void laEdadQuedaVaciaConUnMesInvalido() {
        Stage ventana = completarFormulario("30111222", "10", "13", "1985");

        assertThat(texto(ventana, "edadInput")).isEmpty();
    }

    @Test
    void laEdadQuedaVaciaConUnaFechaFutura() {
        String anoQueViene = String.valueOf(LocalDate.now().getYear() + 1);
        Stage ventana = completarFormulario("30111222", "1", "1", anoQueViene);

        assertThat(texto(ventana, "edadInput")).isEmpty();
    }

    @Test
    void noGuardaSiFaltanCamposObligatorios() {
        Stage ventana = completarFormulario("30111222", "7", "3", "1985");
        escribir(ventana, "numeroAfiliadoInput", "");

        clic(ventana, "Almacenar paciente");

        assertThat(primeraAlerta().titulo()).isEqualTo("Campos incompletos");
        assertThat(pacienteRepository.count()).isZero();
    }

    @Test
    void noGuardaUnTelefonoConLetras() {
        Stage ventana = completarFormulario("30111222", "7", "3", "1985");
        escribir(ventana, "telefonoInput", "11-5555");

        clic(ventana, "Almacenar paciente");

        assertThat(primeraAlerta().titulo()).isEqualTo("Teléfono inválido");
        assertThat(pacienteRepository.count()).isZero();
    }

    @Test
    void noGuardaUnDocumentoConLetras() {
        Stage ventana = completarFormulario("30.111.222", "7", "3", "1985");

        clic(ventana, "Almacenar paciente");

        assertThat(primeraAlerta().titulo()).isEqualTo("Documento inválido");
        assertThat(pacienteRepository.count()).isZero();
    }

    @Test
    void noGuardaUnaFechaFutura() {
        String anoQueViene = String.valueOf(LocalDate.now().getYear() + 1);
        Stage ventana = completarFormulario("30111222", "1", "1", anoQueViene);

        clic(ventana, "Almacenar paciente");

        assertThat(primeraAlerta().titulo()).isEqualTo("Fecha inválida");
        assertThat(pacienteRepository.count()).isZero();
    }

    @Test
    void noGuardaUnaFechaQueNoExiste() {
        Stage ventana = completarFormulario("30111222", "31", "2", "1985");

        clic(ventana, "Almacenar paciente");

        assertThat(primeraAlerta().titulo()).isEqualTo("Fecha inválida");
        assertThat(pacienteRepository.count()).isZero();
    }

    @Test
    void noGuardaUnDocumentoQueYaExiste() {
        crearPaciente("30111222");
        Stage ventana = completarFormulario("30111222", "7", "3", "1985");

        clic(ventana, "Almacenar paciente");

        assertThat(ultimaAlerta().titulo()).isEqualTo("Documento existente");
        assertThat(pacienteRepository.count()).isEqualTo(1);
        assertThat(titulo(ventana)).isNull();
    }

    @Test
    void volverAlInicioNoGuardaNada() {
        Stage ventana = completarFormulario("30111222", "7", "3", "1985");

        clic(ventana, "Volver al inicio");

        assertThat(titulo(ventana)).isEqualTo("Sistema de Historias Clínicas");
        assertThat(pacienteRepository.count()).isZero();
    }
}
