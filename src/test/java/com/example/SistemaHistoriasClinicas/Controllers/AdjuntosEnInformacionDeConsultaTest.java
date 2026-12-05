package com.example.SistemaHistoriasClinicas.Controllers;

import com.example.SistemaHistoriasClinicas.Models.ArchivoAdjunto;
import com.example.SistemaHistoriasClinicas.Models.Consulta;
import com.example.SistemaHistoriasClinicas.Models.Paciente;
import com.example.SistemaHistoriasClinicas.Soporte.Fx;
import com.example.SistemaHistoriasClinicas.Soporte.PruebaDeVista;
import javafx.scene.Node;
import javafx.scene.control.Hyperlink;
import javafx.scene.layout.VBox;
import javafx.stage.Stage;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.after;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.timeout;
import static org.mockito.Mockito.verify;

class AdjuntosEnInformacionDeConsultaTest extends PruebaDeVista {

    @TempDir
    Path temporal;

    private Consulta consultaConAdjuntos(Paciente paciente, String... nombres) throws IOException {
        List<Path> archivos = new java.util.ArrayList<>();
        for (String nombre : nombres) {
            archivos.add(Files.writeString(temporal.resolve(nombre), nombre));
        }
        return consultaService.almacenarNuevaConsulta(
                new Consulta(paciente, "Control", LocalDate.of(2026, 4, 1), "Sano"), List.of(), archivos);
    }

    private Stage abrirConsulta(Consulta consulta, Paciente paciente) {
        return abrir("InformacionDeConsulta", InformacionDeConsultaController.class,
                c -> c.setConsulta(consulta, paciente));
    }

    private List<String> textosDeAdjuntos(Stage ventana) {
        VBox contenedor = nodo(ventana, "adjuntosContenedor");
        return Fx.obtener(() -> contenedor.getChildren().stream()
                .map(nodo -> nodo instanceof javafx.scene.control.Labeled etiqueta ? etiqueta.getText() : "")
                .toList());
    }

    private Path copiaGuardada(Consulta consulta, int indice) {
        ArchivoAdjunto adjunto = archivoAdjuntoRepository.findByConsultaId(consulta.getId()).get(indice);
        return almacenamientoDeAdjuntos.resolver(adjunto.getRutaRelativa());
    }

    @Test
    void sinAdjuntosLoIndica() throws IOException {
        Paciente paciente = crearPaciente("30111222");
        Consulta consulta = consultaConAdjuntos(paciente);

        Stage ventana = abrirConsulta(consulta, paciente);

        assertThat(textosDeAdjuntos(ventana)).containsExactly("Sin archivos adjuntos");
    }

    @Test
    void muestraUnLinkPorAdjuntoConSuNombre() throws IOException {
        Paciente paciente = crearPaciente("30111222");
        Consulta consulta = consultaConAdjuntos(paciente, "informe.pdf", "receta.docx");

        Stage ventana = abrirConsulta(consulta, paciente);

        VBox contenedor = nodo(ventana, "adjuntosContenedor");
        List<Node> hijos = Fx.obtener(() -> List.copyOf(contenedor.getChildren()));
        assertThat(hijos).allMatch(hijo -> hijo instanceof Hyperlink);
        assertThat(textosDeAdjuntos(ventana)).containsExactly("informe.pdf", "receta.docx");
        assertThat(Fx.obtener(() -> ((Hyperlink) hijos.get(0)).getTooltip().getText()))
                .isEqualTo("Se abre en el navegador");
        assertThat(Fx.obtener(() -> ((Hyperlink) hijos.get(1)).getTooltip().getText()))
                .contains("programa instalado");
    }

    @Test
    void alHacerClicAbreLaCopiaGuardada() throws Exception {
        Paciente paciente = crearPaciente("30111222");
        Consulta consulta = consultaConAdjuntos(paciente, "informe.pdf", "foto.png");
        Stage ventana = abrirConsulta(consulta, paciente);

        clic(ventana, "foto.png");

        verify(abridorDeArchivos, timeout(5000)).abrir(copiaGuardada(consulta, 1));
        verify(abridorDeArchivos, after(200).never()).abrir(copiaGuardada(consulta, 0));
        assertThat(alertas).isEmpty();
    }

    @Test
    void avisaSiLaCopiaFueBorrada() throws Exception {
        Paciente paciente = crearPaciente("30111222");
        Consulta consulta = consultaConAdjuntos(paciente, "informe.pdf");
        Files.delete(copiaGuardada(consulta, 0));
        Stage ventana = abrirConsulta(consulta, paciente);

        clic(ventana, "informe.pdf");

        assertThat(ultimaAlerta().titulo()).isEqualTo("Archivo no encontrado");
        verify(abridorDeArchivos, never()).abrir(any());
    }

    @Test
    void avisaSiNoSePudoAbrir() throws Exception {
        Paciente paciente = crearPaciente("30111222");
        Consulta consulta = consultaConAdjuntos(paciente, "planilla.xlsx");
        doThrow(new IOException("No hay un programa instalado para abrir planilla.xlsx"))
                .when(abridorDeArchivos).abrir(any());
        Stage ventana = abrirConsulta(consulta, paciente);

        clic(ventana, "planilla.xlsx");

        Alerta alerta = esperarAlerta();
        assertThat(alerta.titulo()).isEqualTo("No se pudo abrir el archivo");
        assertThat(alerta.mensaje()).contains("No hay un programa instalado");
    }

    @Test
    void noPermiteEditarLosAdjuntos() throws IOException {
        Paciente paciente = crearPaciente("30111222");
        Consulta consulta = consultaConAdjuntos(paciente, "informe.pdf");

        Stage ventana = abrirConsulta(consulta, paciente);

        assertThat(hayBoton(ventana, "Quitar")).isFalse();
        assertThat(hayBoton(ventana, "Adjuntar archivos")).isFalse();
        verify(selectorDeArchivos, never()).elegirAdjuntos(any());
    }

    @Test
    void desdeLaFichaDelPacienteSeVenLosAdjuntosDeCadaConsulta() throws IOException {
        Paciente paciente = crearPaciente("30111222");
        consultaConAdjuntos(paciente, "informe.pdf");
        Stage ventana = abrir("InformacionPaciente", InformacionPacienteController.class,
                c -> c.setPaciente(recargarPaciente("30111222")));

        clicEnFila(ventana, "consultasLista", "01/04/2026");

        assertThat(titulo(ventana)).isEqualTo("Información de la consulta");
        assertThat(textosDeAdjuntos(ventana)).containsExactly("informe.pdf");
        VBox contenedor = nodo(ventana, "adjuntosContenedor");
        assertThat(Fx.obtener(() -> contenedor.getChildren().get(0))).isInstanceOf(Hyperlink.class);
    }
}
