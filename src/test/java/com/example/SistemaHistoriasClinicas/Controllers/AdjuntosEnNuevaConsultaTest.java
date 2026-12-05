package com.example.SistemaHistoriasClinicas.Controllers;

import com.example.SistemaHistoriasClinicas.Models.ArchivoAdjunto;
import com.example.SistemaHistoriasClinicas.Models.Consulta;
import com.example.SistemaHistoriasClinicas.Models.Paciente;
import com.example.SistemaHistoriasClinicas.Soporte.Fx;
import com.example.SistemaHistoriasClinicas.Soporte.PruebaDeVista;
import javafx.scene.control.ListView;
import javafx.stage.Stage;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

class AdjuntosEnNuevaConsultaTest extends PruebaDeVista {

    @TempDir
    Path temporal;

    private Path archivo(String nombre) throws IOException {
        return Files.writeString(temporal.resolve(nombre), "contenido de " + nombre);
    }

    private Stage abrirNuevaConsulta(Paciente paciente) {
        return abrir("NuevaConsulta", NuevaConsultaController.class, c -> c.setPaciente(paciente));
    }

    private void elegirEnElSelector(Path... archivos) {
        when(selectorDeArchivos.elegirAdjuntos(any())).thenReturn(List.of(archivos));
    }

    private List<ArchivoAdjunto> adjuntosGuardados() {
        Consulta consulta = consultaRepository.findAll().get(0);
        return archivoAdjuntoRepository.findByConsultaId(consulta.getId());
    }

    @Test
    void arrancaSinAdjuntos() {
        Stage ventana = abrirNuevaConsulta(crearPaciente("30111222"));

        assertThat(filas(ventana, "adjuntosLista")).isEmpty();
        assertThat(hayBoton(ventana, "Adjuntar archivos")).isTrue();
    }

    @Test
    void adjuntaVariosArchivosALaVez() throws IOException {
        Stage ventana = abrirNuevaConsulta(crearPaciente("30111222"));
        elegirEnElSelector(archivo("informe.pdf"), archivo("radiografía.jpg"), archivo("receta.docx"),
                archivo("planilla.xlsx"));

        clic(ventana, "Adjuntar archivos");

        assertThat(alertas).isEmpty();
        // La lista muestra unas 3 filas a la vez: se comparan todos sus elementos.
        ListView<Path> lista = nodo(ventana, "adjuntosLista");
        assertThat(Fx.obtener(() -> lista.getItems().stream().map(a -> a.getFileName().toString()).toList()))
                .containsExactly("informe.pdf", "radiografía.jpg", "receta.docx", "planilla.xlsx");
    }

    @Test
    void sePuedeAdjuntarEnVariasTandas() throws IOException {
        Stage ventana = abrirNuevaConsulta(crearPaciente("30111222"));
        elegirEnElSelector(archivo("a.pdf"));
        clic(ventana, "Adjuntar archivos");
        elegirEnElSelector(archivo("b.png"));
        clic(ventana, "Adjuntar archivos");

        assertThat(filas(ventana, "adjuntosLista")).containsExactly("a.pdf", "b.png");
    }

    @Test
    void cancelarLaVentanaDeArchivosNoCambiaNada() throws IOException {
        Stage ventana = abrirNuevaConsulta(crearPaciente("30111222"));
        elegirEnElSelector(archivo("a.pdf"));
        clic(ventana, "Adjuntar archivos");
        elegirEnElSelector();

        clic(ventana, "Adjuntar archivos");

        assertThat(alertas).isEmpty();
        assertThat(filas(ventana, "adjuntosLista")).containsExactly("a.pdf");
    }

    @Test
    void rechazaTiposNoPermitidosYAdjuntaLosDemas() throws IOException {
        Stage ventana = abrirNuevaConsulta(crearPaciente("30111222"));
        elegirEnElSelector(archivo("programa.exe"), archivo("informe.pdf"), archivo("notas.txt"));

        clic(ventana, "Adjuntar archivos");

        assertThat(ultimaAlerta().titulo()).isEqualTo("Archivo no permitido");
        assertThat(ultimaAlerta().mensaje()).contains("programa.exe", "notas.txt").doesNotContain("informe.pdf");
        assertThat(filas(ventana, "adjuntosLista")).containsExactly("informe.pdf");
    }

    @Test
    void noAdjuntaDosVecesElMismoArchivo() throws IOException {
        Stage ventana = abrirNuevaConsulta(crearPaciente("30111222"));
        Path pdf = archivo("informe.pdf");
        elegirEnElSelector(pdf);
        clic(ventana, "Adjuntar archivos");

        clic(ventana, "Adjuntar archivos");

        assertThat(ultimaAlerta().titulo()).isEqualTo("Archivo repetido");
        assertThat(filas(ventana, "adjuntosLista")).containsExactly("informe.pdf");
    }

    @Test
    void quitaUnAdjuntoAntesDeAceptar() throws IOException {
        Stage ventana = abrirNuevaConsulta(crearPaciente("30111222"));
        elegirEnElSelector(archivo("a.pdf"), archivo("b.pdf"));
        clic(ventana, "Adjuntar archivos");

        clic(ventana, "Quitar");
        clic(ventana, "Aceptar");

        assertThat(adjuntosGuardados()).extracting(ArchivoAdjunto::getNombreOriginal).containsExactly("b.pdf");
    }

    @Test
    void alAceptarGuardaCopiasDeLosAdjuntos() throws IOException {
        Stage ventana = abrirNuevaConsulta(crearPaciente("30111222"));
        elegirEnElSelector(archivo("informe.pdf"), archivo("receta.doc"));
        clic(ventana, "Adjuntar archivos");

        clic(ventana, "Aceptar");

        assertThat(titulo(ventana)).isEqualTo("Información del paciente");
        List<ArchivoAdjunto> adjuntos = adjuntosGuardados();
        assertThat(adjuntos).extracting(ArchivoAdjunto::getNombreOriginal).containsExactly("informe.pdf", "receta.doc");
        assertThat(almacenamientoDeAdjuntos.resolver(adjuntos.get(0).getRutaRelativa()))
                .hasContent("contenido de informe.pdf");
    }

    @Test
    void sinAdjuntosLaConsultaSeGuardaIgual() {
        Stage ventana = abrirNuevaConsulta(crearPaciente("30111222"));

        clic(ventana, "Aceptar");

        assertThat(consultaRepository.count()).isEqualTo(1);
        assertThat(archivoAdjuntoRepository.count()).isZero();
    }

    @Test
    void losAdjuntosSeConservanAlIrALaboratorioYEditarPaciente() throws IOException {
        Stage ventana = abrirNuevaConsulta(crearPaciente("30111222"));
        elegirEnElSelector(archivo("informe.pdf"));
        clic(ventana, "Adjuntar archivos");

        clic(ventana, "Datos de laboratorio");
        clic(ventana, "Volver a la consulta");
        assertThat(filas(ventana, "adjuntosLista")).containsExactly("informe.pdf");

        clic(ventana, "Editar medicación y actividad física");
        clic(ventana, "Guardar");
        assertThat(filas(ventana, "adjuntosLista")).containsExactly("informe.pdf");

        clic(ventana, "Aceptar");
        assertThat(adjuntosGuardados()).hasSize(1);
    }

    @Test
    void siElArchivoSeBorroAntesDeAceptarAvisaYNoGuarda() throws IOException {
        Stage ventana = abrirNuevaConsulta(crearPaciente("30111222"));
        Path pdf = archivo("informe.pdf");
        elegirEnElSelector(pdf);
        clic(ventana, "Adjuntar archivos");
        Files.delete(pdf);

        clic(ventana, "Aceptar");

        assertThat(ultimaAlerta().titulo()).isEqualTo("No se pudo guardar la consulta");
        assertThat(consultaRepository.count()).isZero();
        assertThat(titulo(ventana)).isNull();
        assertThat(filas(ventana, "adjuntosLista")).containsExactly("informe.pdf");
    }

    @Test
    void losAdjuntosNoPasanALaConsultaSiguiente() throws IOException {
        Stage ventana = abrirNuevaConsulta(crearPaciente("30111222"));
        elegirEnElSelector(archivo("informe.pdf"));
        clic(ventana, "Adjuntar archivos");
        clic(ventana, "Aceptar");

        clic(ventana, "Nueva Consulta");

        assertThat(filas(ventana, "adjuntosLista")).isEmpty();
    }
}
