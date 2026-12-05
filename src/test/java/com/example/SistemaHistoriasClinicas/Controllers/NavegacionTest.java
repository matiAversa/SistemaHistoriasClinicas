package com.example.SistemaHistoriasClinicas.Controllers;

import com.example.SistemaHistoriasClinicas.Models.Paciente;
import com.example.SistemaHistoriasClinicas.Soporte.Fx;
import com.example.SistemaHistoriasClinicas.Soporte.PruebaDeVista;
import javafx.geometry.Rectangle2D;
import javafx.scene.Scene;
import javafx.stage.Stage;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

/** Al cambiar de pantalla la ventana conserva su tamaño y su posición. */
class NavegacionTest extends PruebaDeVista {

    private Rectangle2D ubicar(Stage ventana) {
        Fx.ejecutar(() -> {
            ventana.setX(40);
            ventana.setY(30);
            ventana.setWidth(1000);
            ventana.setHeight(720);
        });
        // El gestor de ventanas puede ajustar la posición un instante después
        // (por ejemplo para no tapar la barra superior): se espera a que se estabilice.
        Rectangle2D anterior = null;
        Rectangle2D actual = medir(ventana);
        for (int intento = 0; intento < 20 && !actual.equals(anterior); intento++) {
            esperar(150);
            anterior = actual;
            actual = medir(ventana);
        }
        return actual;
    }

    private static void esperar(long milisegundos) {
        try {
            Thread.sleep(milisegundos);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }

    private Rectangle2D medir(Stage ventana) {
        return Fx.obtener(() -> new Rectangle2D(ventana.getX(), ventana.getY(), ventana.getWidth(), ventana.getHeight()));
    }

    @Test
    void recorrerTodasLasPantallasNoMueveNiRedimensionaLaVentana() {
        crearPaciente("30111222");
        Stage ventana = abrir("Inicio");
        Rectangle2D inicial = ubicar(ventana);
        Scene escena = Fx.obtener(ventana::getScene);

        escribir(ventana, "documentoInput", "30111222");
        clic(ventana, "Buscar");
        assertThat(titulo(ventana)).isEqualTo("Información del paciente");
        assertThat(medir(ventana)).isEqualTo(inicial);

        clic(ventana, "Nueva Consulta");
        assertThat(titulo(ventana)).isEqualTo("Nueva consulta");
        assertThat(medir(ventana)).isEqualTo(inicial);

        clic(ventana, "Datos de laboratorio");
        assertThat(medir(ventana)).isEqualTo(inicial);
        clic(ventana, "Volver a la consulta");

        clic(ventana, "Editar medicación y actividad física");
        assertThat(medir(ventana)).isEqualTo(inicial);
        clic(ventana, "Volver a la consulta");

        clic(ventana, "Aceptar");
        assertThat(titulo(ventana)).isEqualTo("Información del paciente");
        assertThat(medir(ventana)).isEqualTo(inicial);

        clic(ventana, "Volver al inicio");
        clic(ventana, "Nuevo paciente");
        assertThat(medir(ventana)).isEqualTo(inicial);
        clic(ventana, "Volver al inicio");

        assertThat(titulo(ventana)).isEqualTo("Sistema de Historias Clínicas");
        assertThat(medir(ventana)).isEqualTo(inicial);
        // Siempre es la misma escena: solo cambia su contenido.
        assertThat(Fx.obtener(ventana::getScene)).isSameAs(escena);
    }

    @Test
    void abrirUnaConsultaYVolverNoMueveLaVentana() {
        Paciente paciente = crearPaciente("30111222");
        crearConsulta(paciente, java.time.LocalDate.of(2026, 4, 1), "x", "y");
        Stage ventana = abrir("InformacionPaciente", InformacionPacienteController.class,
                c -> c.setPaciente(recargarPaciente("30111222")));
        Rectangle2D inicial = ubicar(ventana);

        clicEnFila(ventana, "consultasLista", "01/04/2026");
        assertThat(titulo(ventana)).isEqualTo("Información de la consulta");
        assertThat(medir(ventana)).isEqualTo(inicial);

        clic(ventana, "Volver");
        assertThat(medir(ventana)).isEqualTo(inicial);
    }
}
