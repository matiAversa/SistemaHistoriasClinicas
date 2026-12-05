package com.example.SistemaHistoriasClinicas.Services;

import com.example.SistemaHistoriasClinicas.Models.Consulta;
import com.example.SistemaHistoriasClinicas.Models.DatoLaboratorio;
import com.example.SistemaHistoriasClinicas.Models.Paciente;
import com.example.SistemaHistoriasClinicas.Soporte.PruebaConBaseDeDatos;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

import java.time.LocalDate;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class LaboratorioServiceTest extends PruebaConBaseDeDatos {

    @Autowired
    private DatoLaboratorioService datoLaboratorioService;

    @Autowired
    private ValorDatoLaboratorioService valorDatoLaboratorioService;

    @Test
    void alIniciarSeCargaElCatalogoDeDatosDeLaboratorio() {
        assertThat(datoLaboratorioRepository.findAll())
                .extracting(DatoLaboratorio::getNombre)
                .hasSize(16)
                .contains("Hematocrito", "Hemoglobina", "Colesterol LDL", "Vitamina B12", "Orina");
    }

    @Test
    void laCargaInicialNoDuplicaSiYaHayDatos() {
        datoLaboratorioService.cargarDatosInicialesSiLaTablaEstaVacia();
        datoLaboratorioService.cargarDatosInicialesSiLaTablaEstaVacia();

        assertThat(datoLaboratorioRepository.count()).isEqualTo(16);
    }

    @Test
    void listaElCatalogoOrdenadoAlfabeticamente() {
        List<String> nombres = datoLaboratorioService.listarTodos().stream()
                .map(DatoLaboratorio::getNombre)
                .toList();

        assertThat(nombres).isSortedAccordingTo(String::compareToIgnoreCase);
        assertThat(nombres.get(0)).isEqualTo("Birirubina");
    }

    @Test
    void listaLosValoresDeUnaConsultaOrdenadosPorNombre() {
        Paciente paciente = crearPaciente("30111222");
        Consulta consulta = crearConsulta(paciente, LocalDate.now(), "x", "y",
                valor("Urea", 40), valor("Colesterol", 190), valor("Hemoglobina", 13.5));
        crearConsulta(paciente, LocalDate.now(), "otra", "otra", valor("TGO", 20));

        assertThat(valorDatoLaboratorioService.listarPorConsulta(consulta.getId()))
                .extracting(v -> v.getDatoLaboratorio().getNombre())
                .containsExactly("Colesterol", "Hemoglobina", "Urea");
    }

    @Test
    void sinConsultaNoHayValores() {
        assertThat(valorDatoLaboratorioService.listarPorConsulta(null)).isEmpty();
        assertThat(valorDatoLaboratorioService.listarPorConsulta(12345)).isEmpty();
    }
}
