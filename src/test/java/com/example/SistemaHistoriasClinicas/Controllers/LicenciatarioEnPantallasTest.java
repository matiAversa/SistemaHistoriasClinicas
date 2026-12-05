package com.example.SistemaHistoriasClinicas.Controllers;

import com.example.SistemaHistoriasClinicas.Soporte.Fx;
import com.example.SistemaHistoriasClinicas.Soporte.PruebaDeVista;
import javafx.scene.control.Label;
import javafx.stage.Stage;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

/** "Licenciado a: ..." al pie de Inicio y en el título de las demás pantallas. */
class LicenciatarioEnPantallasTest extends PruebaDeVista {

    private static final String CLIENTE = "Consultorio Dr. Pérez";

    @Test
    void inicioLoMuestraAlPieYNoEnElTitulo() {
        Ventanas.setLicenciatario(CLIENTE);
        crearPaciente("30111222");
        Stage ventana = abrir("Inicio");

        Label pie = nodo(ventana, "licenciaLabel");
        assertThat(Fx.obtener(pie::isVisible)).isTrue();
        assertThat(texto(ventana, "licenciaLabel")).isEqualTo("Licenciado a: " + CLIENTE);

        clic(ventana, "Nuevo paciente");
        clic(ventana, "Volver al inicio");
        assertThat(titulo(ventana)).isEqualTo(Ventanas.TITULO_INICIO);
    }

    @Test
    void lasDemasPantallasLoMuestranEnElTitulo() {
        Ventanas.setLicenciatario(CLIENTE);
        crearPaciente("30111222");
        Stage ventana = abrir("Inicio");
        String sufijo = " — Licenciado a: " + CLIENTE;

        escribir(ventana, "documentoInput", "30111222");
        clic(ventana, "Buscar");
        assertThat(titulo(ventana)).isEqualTo("Información del paciente" + sufijo);

        clic(ventana, "Nueva Consulta");
        assertThat(titulo(ventana)).isEqualTo("Nueva consulta" + sufijo);

        clic(ventana, "Datos de laboratorio");
        assertThat(titulo(ventana)).isEqualTo("Datos de laboratorio" + sufijo);
        clic(ventana, "Volver a la consulta");

        clic(ventana, "Editar medicación y actividad física");
        assertThat(titulo(ventana)).isEqualTo("Editar información del paciente" + sufijo);
    }

    @Test
    void sinLicenciaNoMuestraNada() {
        Stage ventana = abrir("Inicio");

        Label pie = nodo(ventana, "licenciaLabel");
        assertThat(Fx.obtener(pie::isVisible)).isFalse();

        clic(ventana, "Nuevo paciente");
        assertThat(titulo(ventana)).isEqualTo("Nuevo paciente");
    }
}
