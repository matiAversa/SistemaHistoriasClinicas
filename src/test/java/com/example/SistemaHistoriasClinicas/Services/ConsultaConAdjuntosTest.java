package com.example.SistemaHistoriasClinicas.Services;

import com.example.SistemaHistoriasClinicas.Models.ArchivoAdjunto;
import com.example.SistemaHistoriasClinicas.Models.Consulta;
import com.example.SistemaHistoriasClinicas.Models.Paciente;
import com.example.SistemaHistoriasClinicas.Soporte.PruebaConBaseDeDatos;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class ConsultaConAdjuntosTest extends PruebaConBaseDeDatos {

    @Autowired
    private ArchivoAdjuntoService archivoAdjuntoService;

    @Autowired
    private PlatformTransactionManager transactionManager;

    @TempDir
    Path temporal;

    private Path archivo(String nombre, String contenido) throws IOException {
        return Files.writeString(temporal.resolve(nombre), contenido);
    }

    private Consulta nuevaConsulta(Paciente paciente) {
        return new Consulta(paciente, "Control", LocalDate.of(2026, 4, 1), "Sano");
    }

    @Test
    void guardaCopiasDeLosAdjuntosConSuNombreOriginal() throws IOException {
        Paciente paciente = crearPaciente("30111222");
        Path pdf = archivo("análisis.pdf", "pdf");
        Path word = archivo("derivación.docx", "word");

        Consulta guardada = consultaService.almacenarNuevaConsulta(nuevaConsulta(paciente), List.of(), List.of(pdf, word));

        List<ArchivoAdjunto> adjuntos = archivoAdjuntoService.listarPorConsulta(guardada.getId());
        assertThat(adjuntos).extracting(ArchivoAdjunto::getNombreOriginal)
                .containsExactly("análisis.pdf", "derivación.docx");
        assertThat(archivoAdjuntoService.rutaDe(adjuntos.get(0)))
                .startsWith(carpetaDeAdjuntos())
                .hasContent("pdf");
        assertThat(archivoAdjuntoService.rutaDe(adjuntos.get(1))).hasContent("word");
    }

    @Test
    void laCopiaNoDependeDelArchivoOriginal() throws IOException {
        Paciente paciente = crearPaciente("30111222");
        Path pdf = archivo("informe.pdf", "original");
        Consulta guardada = consultaService.almacenarNuevaConsulta(nuevaConsulta(paciente), List.of(), List.of(pdf));

        Files.delete(pdf);

        ArchivoAdjunto adjunto = archivoAdjuntoService.listarPorConsulta(guardada.getId()).get(0);
        assertThat(archivoAdjuntoService.rutaDe(adjunto)).hasContent("original");
    }

    @Test
    void losAdjuntosDeCadaConsultaQuedanSeparados() throws IOException {
        Paciente paciente = crearPaciente("30111222");
        Consulta primera = consultaService.almacenarNuevaConsulta(nuevaConsulta(paciente), List.of(),
                List.of(archivo("a.pdf", "a")));
        Consulta segunda = consultaService.almacenarNuevaConsulta(nuevaConsulta(paciente), List.of(),
                List.of(archivo("b.png", "b"), archivo("c.xlsx", "c")));

        assertThat(archivoAdjuntoService.listarPorConsulta(primera.getId())).hasSize(1);
        assertThat(archivoAdjuntoService.listarPorConsulta(segunda.getId())).hasSize(2);
    }

    @Test
    void sinAdjuntosNoCreaCarpetas() {
        Paciente paciente = crearPaciente("30111222");

        Consulta guardada = consultaService.almacenarNuevaConsulta(nuevaConsulta(paciente), null, null);

        assertThat(archivoAdjuntoService.listarPorConsulta(guardada.getId())).isEmpty();
        assertThat(carpetaDeAdjuntos()).doesNotExist();
    }

    @Test
    void rechazaTiposNoPermitidosSinGuardarNada() throws IOException {
        Paciente paciente = crearPaciente("30111222");
        Path pdf = archivo("informe.pdf", "x");
        Path exe = archivo("programa.exe", "x");

        assertThatThrownBy(() -> consultaService.almacenarNuevaConsulta(nuevaConsulta(paciente), List.of(),
                List.of(pdf, exe)))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("programa.exe");

        assertThat(consultaRepository.count()).isZero();
        assertThat(archivoAdjuntoRepository.count()).isZero();
        assertThat(carpetaDeAdjuntos()).doesNotExist();
    }

    @Test
    void rechazaUnArchivoQueYaNoExiste() {
        Paciente paciente = crearPaciente("30111222");

        assertThatThrownBy(() -> consultaService.almacenarNuevaConsulta(nuevaConsulta(paciente), List.of(),
                List.of(temporal.resolve("borrado.pdf"))))
                .isInstanceOf(IllegalArgumentException.class);

        assertThat(consultaRepository.count()).isZero();
    }

    @Test
    void siLaTransaccionSeDeshaceSeBorranLasCopias() throws IOException {
        Paciente paciente = crearPaciente("30111222");
        Path pdf = archivo("informe.pdf", "x");

        new TransactionTemplate(transactionManager).executeWithoutResult(estado -> {
            consultaService.almacenarNuevaConsulta(nuevaConsulta(paciente), List.of(), List.of(pdf));
            assertThat(carpetaDeAdjuntos().resolve("consulta-" + consultaRepository.findAll().get(0).getId()))
                    .isDirectory();
            estado.setRollbackOnly();
        });

        assertThat(consultaRepository.count()).isZero();
        assertThat(archivoAdjuntoRepository.count()).isZero();
        try (var contenido = Files.list(carpetaDeAdjuntos())) {
            assertThat(contenido).isEmpty();
        }
    }

    @Test
    void sinConsultaNoHayAdjuntos() {
        assertThat(archivoAdjuntoService.listarPorConsulta(null)).isEmpty();
    }
}
