package com.example.SistemaHistoriasClinicas.Controllers;

import com.example.SistemaHistoriasClinicas.Models.DatoLaboratorio;
import com.example.SistemaHistoriasClinicas.Models.Paciente;
import com.example.SistemaHistoriasClinicas.Models.ValorDatoLaboratorio;
import com.example.SistemaHistoriasClinicas.Soporte.Fx;
import com.example.SistemaHistoriasClinicas.Soporte.PruebaDeVista;
import javafx.scene.control.ComboBox;
import javafx.scene.control.TextField;
import javafx.stage.Stage;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class ValoresLaboratorioControllerTest extends PruebaDeVista {

    private final List<ValorDatoLaboratorio> valores = new ArrayList<>();

    private Stage abrirLaboratorio(Paciente paciente) {
        return abrir("ValoresLaboratorio", ValoresLaboratorioController.class,
                c -> c.preparar(paciente, "Datos", "Diagnóstico", valores, List.of()));
    }

    private void seleccionar(Stage ventana, String nombreDato) {
        ComboBox<DatoLaboratorio> combo = nodo(ventana, "datosLaboratorioCombo");
        Fx.ejecutar(() -> combo.getItems().stream()
                .filter(dato -> nombreDato.equals(dato.getNombre()))
                .findFirst()
                .ifPresent(combo.getSelectionModel()::select));
    }

    private void agregar(Stage ventana, String nombreDato, String valor) {
        seleccionar(ventana, nombreDato);
        escribir(ventana, "valorInput", valor);
        clic(ventana, "Confirmar");
    }

    @Test
    void elComboMuestraElCatalogoOrdenado() {
        Stage ventana = abrirLaboratorio(crearPaciente("30111222"));
        ComboBox<DatoLaboratorio> combo = nodo(ventana, "datosLaboratorioCombo");

        List<String> nombres = Fx.obtener(() -> combo.getItems().stream().map(DatoLaboratorio::getNombre).toList());

        assertThat(nombres).hasSize(16).isSortedAccordingTo(String::compareToIgnoreCase);
    }

    @Test
    void elValorYConfirmarSeHabilitanAlElegirUnDato() {
        Stage ventana = abrirLaboratorio(crearPaciente("30111222"));
        TextField valorInput = nodo(ventana, "valorInput");

        assertThat(Fx.obtener(valorInput::isDisabled)).isTrue();
        assertThat(botonDeshabilitado(ventana, "confirmarButton")).isTrue();

        seleccionar(ventana, "Urea");

        assertThat(Fx.obtener(valorInput::isDisabled)).isFalse();
        assertThat(botonDeshabilitado(ventana, "confirmarButton")).isFalse();
    }

    @Test
    void agregaValoresEnterosYDecimales() {
        Stage ventana = abrirLaboratorio(crearPaciente("30111222"));

        agregar(ventana, "Urea", "40");
        agregar(ventana, "Hemoglobina", "13.5");

        assertThat(alertas).isEmpty();
        assertThat(filas(ventana, "valoresLista")).containsExactly("Urea: 40", "Hemoglobina: 13.5");
        assertThat(valores).extracting(ValorDatoLaboratorio::getValor).containsExactly(40.0, 13.5);
        assertThat(texto(ventana, "valorInput")).isEmpty();
    }

    @Test
    void rechazaValoresConComaOTexto() {
        Stage ventana = abrirLaboratorio(crearPaciente("30111222"));

        agregar(ventana, "Urea", "13,5");
        assertThat(ultimaAlerta().titulo()).isEqualTo("Valor inválido");

        agregar(ventana, "Urea", "abc");
        agregar(ventana, "Urea", "-3");
        agregar(ventana, "Urea", "");

        assertThat(alertas).hasSize(4).allMatch(a -> a.titulo().equals("Valor inválido"));
        assertThat(valores).isEmpty();
    }

    @Test
    void rechazaValoresFueraDeRango() {
        Stage ventana = abrirLaboratorio(crearPaciente("30111222"));

        agregar(ventana, "Urea", "100000");

        assertThat(ultimaAlerta().titulo()).isEqualTo("Valor fuera de rango");
        assertThat(valores).isEmpty();
    }

    @Test
    void aceptaElValorMaximo() {
        Stage ventana = abrirLaboratorio(crearPaciente("30111222"));

        agregar(ventana, "Urea", "99999.9999");

        assertThat(alertas).isEmpty();
        assertThat(valores).hasSize(1);
    }

    @Test
    void noPermiteCargarDosVecesElMismoDato() {
        Stage ventana = abrirLaboratorio(crearPaciente("30111222"));

        agregar(ventana, "Urea", "40");
        agregar(ventana, "Urea", "41");

        assertThat(ultimaAlerta().titulo()).isEqualTo("Dato repetido");
        assertThat(valores).hasSize(1);
    }

    @Test
    void quitaUnValorDeLaLista() {
        Stage ventana = abrirLaboratorio(crearPaciente("30111222"));
        agregar(ventana, "Urea", "40");
        agregar(ventana, "TGO", "22");

        clic(ventana, "Quitar");

        assertThat(filas(ventana, "valoresLista")).containsExactly("TGO: 22");
        assertThat(valores).hasSize(1);
    }

    @Test
    void muestraLosValoresQueYaSeHabianCargado() {
        Stage primera = abrirLaboratorio(crearPaciente("30111222"));
        agregar(primera, "Urea", "40");

        Stage segunda = abrirLaboratorio(recargarPaciente("30111222"));

        assertThat(filas(segunda, "valoresLista")).containsExactly("Urea: 40");
    }

    @Test
    void vuelveALaConsultaConLosTextosOriginales() {
        Stage ventana = abrirLaboratorio(crearPaciente("30111222"));

        clic(ventana, "Volver a la consulta");

        assertThat(titulo(ventana)).isEqualTo("Nueva consulta");
        assertThat(texto(ventana, "datosDeConsultaInput")).isEqualTo("Datos");
        assertThat(texto(ventana, "diagnosticoInput")).isEqualTo("Diagnóstico");
    }
}
