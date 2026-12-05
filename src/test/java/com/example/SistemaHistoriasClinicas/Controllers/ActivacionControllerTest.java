package com.example.SistemaHistoriasClinicas.Controllers;

import com.example.SistemaHistoriasClinicas.Soporte.FirmadorDePrueba;
import com.example.SistemaHistoriasClinicas.Soporte.Fx;
import com.example.SistemaHistoriasClinicas.Soporte.PruebaDeVista;
import javafx.scene.control.Label;
import javafx.scene.input.Clipboard;
import javafx.stage.Stage;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Optional;

import static com.example.SistemaHistoriasClinicas.Soporte.FirmadorDePrueba.EQUIPO;
import static com.example.SistemaHistoriasClinicas.Soporte.FirmadorDePrueba.OTRO_EQUIPO;
import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

class ActivacionControllerTest extends PruebaDeVista {

    @TempDir
    Path temporal;

    private Stage abrirActivacion() {
        return abrir("Activacion");
    }

    private boolean visible(Stage ventana, String id) {
        Label etiqueta = nodo(ventana, id);
        return Fx.obtener(etiqueta::isVisible);
    }

    @Test
    void muestraElCodigoDeEsteEquipo() {
        Stage ventana = abrirActivacion();

        assertThat(texto(ventana, "codigoEquipoValor")).isEqualTo(EQUIPO);
        assertThat(visible(ventana, "motivoLabel")).isFalse();
    }

    @Test
    void copiaElCodigoDeEquipoAlPortapapeles() {
        Stage ventana = abrirActivacion();

        clic(ventana, "Copiar");

        assertThat(Fx.obtener(() -> Clipboard.getSystemClipboard().getString())).isEqualTo(EQUIPO);
        assertThat(visible(ventana, "copiadoLabel")).isTrue();
    }

    @Test
    void conUnCodigoValidoActivaYVaAlInicio() {
        Stage ventana = abrirActivacion();
        escribir(ventana, "codigoActivacionInput", FirmadorDePrueba.codigo(EQUIPO, "Consultorio Dr. Pérez"));

        clic(ventana, "Activar");

        assertThat(ultimaAlerta().titulo()).isEqualTo("Sistema activado");
        assertThat(ultimaAlerta().mensaje()).contains("Consultorio Dr. Pérez");
        assertThat(licenciaService.revisarLicenciaGuardada().activa()).isTrue();
        assertThat(titulo(ventana)).isEqualTo(Ventanas.TITULO_INICIO);
        assertThat(texto(ventana, "licenciaLabel")).isEqualTo("Licenciado a: Consultorio Dr. Pérez");
    }

    @Test
    void conUnCodigoDeOtroEquipoNoActiva() {
        Stage ventana = abrirActivacion();
        escribir(ventana, "codigoActivacionInput", FirmadorDePrueba.codigo(OTRO_EQUIPO, "Ana"));

        clic(ventana, "Activar");

        assertThat(ultimaAlerta().titulo()).isEqualTo("No se pudo activar");
        assertThat(ultimaAlerta().mensaje()).contains("otra computadora");
        assertThat(licenciaService.getArchivoLicencia()).doesNotExist();
        assertThat(texto(ventana, "codigoEquipoValor")).isEqualTo(EQUIPO);
    }

    @Test
    void conUnCodigoCualquieraNoActiva() {
        Stage ventana = abrirActivacion();
        escribir(ventana, "codigoActivacionInput", "asd123");

        clic(ventana, "Activar");

        assertThat(ultimaAlerta().mensaje()).contains("no es válido");
        assertThat(Ventanas.getLicenciatario()).isNull();
    }

    @Test
    void sinCodigoAvisa() {
        Stage ventana = abrirActivacion();

        clic(ventana, "Activar");

        assertThat(ultimaAlerta().mensaje()).contains("No se ingresó");
    }

    @Test
    void activaConUnArchivoLic() throws IOException {
        Path archivo = Files.writeString(temporal.resolve("licencia.lic"),
                "# Licencia\n# Cliente: Ana\n" + FirmadorDePrueba.codigo(EQUIPO, "Ana") + "\n");
        when(selectorDeArchivos.elegirLicencia(any())).thenReturn(Optional.of(archivo));
        Stage ventana = abrirActivacion();

        clic(ventana, "Cargar archivo .lic");

        assertThat(ultimaAlerta().titulo()).isEqualTo("Sistema activado");
        assertThat(licenciaService.revisarLicenciaGuardada().licencia().cliente()).isEqualTo("Ana");
    }

    @Test
    void unArchivoLicDeOtroEquipoNoActiva() throws IOException {
        Path archivo = Files.writeString(temporal.resolve("otra.lic"), FirmadorDePrueba.codigo(OTRO_EQUIPO, "Ana"));
        when(selectorDeArchivos.elegirLicencia(any())).thenReturn(Optional.of(archivo));
        Stage ventana = abrirActivacion();

        clic(ventana, "Cargar archivo .lic");

        assertThat(ultimaAlerta().titulo()).isEqualTo("No se pudo activar");
        assertThat(licenciaService.getArchivoLicencia()).doesNotExist();
    }

    @Test
    void cancelarElSelectorDeArchivoNoHaceNada() {
        when(selectorDeArchivos.elegirLicencia(any())).thenReturn(Optional.empty());
        Stage ventana = abrirActivacion();

        clic(ventana, "Cargar archivo .lic");

        assertThat(alertas).isEmpty();
    }

    @Test
    void muestraPorQueSePideActivacion() {
        Stage ventana = abrir("Activacion", ActivacionController.class,
                c -> c.setMotivo("La licencia guardada no es válida para esta computadora."));

        assertThat(visible(ventana, "motivoLabel")).isTrue();
        assertThat(texto(ventana, "motivoLabel")).contains("no es válida para esta computadora");
    }

    @Test
    void siNoSePuedeIdentificarLaComputadoraNoDejaActivar() {
        when(codigoDeEquipo.obtener()).thenThrow(new IllegalStateException("No se pudo obtener el identificador."));

        Stage ventana = abrirActivacion();

        assertThat(texto(ventana, "motivoLabel")).contains("contactá a tu proveedor");
        assertThat(botonDeshabilitado(ventana, "activarButton")).isTrue();
        assertThat(botonDeshabilitado(ventana, "cargarArchivoButton")).isTrue();
    }
}
