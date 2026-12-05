package com.example.SistemaHistoriasClinicas.Adjuntos;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class AlmacenamientoDeAdjuntosTest {

    @TempDir
    Path temporal;

    private AlmacenamientoDeAdjuntos almacenamiento() {
        return new AlmacenamientoDeAdjuntos(temporal.resolve("adjuntos").toString());
    }

    private Path archivo(String nombre, String contenido) throws IOException {
        Path origen = temporal.resolve("origen").resolve(nombre);
        Files.createDirectories(origen.getParent());
        return Files.writeString(origen, contenido);
    }

    @Test
    void copiaElArchivoEnLaCarpetaDeLaConsulta() throws IOException {
        AlmacenamientoDeAdjuntos almacenamiento = almacenamiento();
        Path origen = archivo("informe.pdf", "contenido");

        String relativa = almacenamiento.copiar(origen, 7, 1);

        assertThat(relativa).isEqualTo("consulta-7/1-informe.pdf");
        Path copia = almacenamiento.resolver(relativa);
        assertThat(copia).hasContent("contenido");
        assertThat(origen).exists();
    }

    @Test
    void dosArchivosConElMismoNombreNoSePisan() throws IOException {
        AlmacenamientoDeAdjuntos almacenamiento = almacenamiento();
        Path primero = archivo("a/informe.pdf", "uno");
        Path segundo = archivo("b/informe.pdf", "dos");

        String r1 = almacenamiento.copiar(primero, 3, 1);
        String r2 = almacenamiento.copiar(segundo, 3, 2);

        assertThat(almacenamiento.resolver(r1)).hasContent("uno");
        assertThat(almacenamiento.resolver(r2)).hasContent("dos");
    }

    @Test
    void conservaNombresConEspaciosYAcentos() throws IOException {
        AlmacenamientoDeAdjuntos almacenamiento = almacenamiento();

        String relativa = almacenamiento.copiar(archivo("Análisis de sangre (2026).pdf", "x"), 1, 1);

        assertThat(relativa).isEqualTo("consulta-1/1-Análisis de sangre (2026).pdf");
    }

    @Test
    void noPermiteSalirDeLaCarpetaDeAdjuntos() {
        AlmacenamientoDeAdjuntos almacenamiento = almacenamiento();

        assertThatThrownBy(() -> almacenamiento.resolver("../../etc/passwd"))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void borrarEliminaLaCopiaYLaCarpetaVacia() throws IOException {
        AlmacenamientoDeAdjuntos almacenamiento = almacenamiento();
        String relativa = almacenamiento.copiar(archivo("informe.pdf", "x"), 5, 1);
        Path copia = almacenamiento.resolver(relativa);

        almacenamiento.borrar(relativa);

        assertThat(copia).doesNotExist();
        assertThat(copia.getParent()).doesNotExist();
        assertThat(almacenamiento.getCarpetaBase()).exists();
    }

    @Test
    void borrarNoTocaOtrosAdjuntosDeLaMismaConsulta() throws IOException {
        AlmacenamientoDeAdjuntos almacenamiento = almacenamiento();
        String primero = almacenamiento.copiar(archivo("a.pdf", "a"), 5, 1);
        String segundo = almacenamiento.copiar(archivo("b.pdf", "b"), 5, 2);

        almacenamiento.borrar(primero);

        assertThat(almacenamiento.resolver(segundo)).exists();
    }
}
