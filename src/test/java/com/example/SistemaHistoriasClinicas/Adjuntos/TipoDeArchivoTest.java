package com.example.SistemaHistoriasClinicas.Adjuntos;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.junit.jupiter.api.Test;

import java.nio.file.Path;

import static org.assertj.core.api.Assertions.assertThat;

class TipoDeArchivoTest {

    @ParameterizedTest
    @CsvSource({
            "informe.pdf, PDF",
            "INFORME.PDF, PDF",
            "foto.jpg, IMAGEN",
            "foto.JPEG, IMAGEN",
            "foto.png, IMAGEN",
            "foto.gif, IMAGEN",
            "foto.bmp, IMAGEN",
            "foto.webp, IMAGEN",
            "carta.docx, WORD",
            "carta.doc, WORD",
            "planilla.xlsx, EXCEL",
            "planilla.xls, EXCEL",
            "mi.informe.final.pdf, PDF"
    })
    void reconoceLosTiposPermitidos(String nombre, TipoDeArchivo esperado) {
        assertThat(TipoDeArchivo.de(nombre)).contains(esperado);
        assertThat(TipoDeArchivo.esPermitido(Path.of(nombre))).isTrue();
    }

    @ParameterizedTest
    @ValueSource(strings = {"virus.exe", "notas.txt", "sinextension", "termina.", "comprimido.zip", "pdf"})
    void rechazaLosDemasArchivos(String nombre) {
        assertThat(TipoDeArchivo.de(nombre)).isEmpty();
        assertThat(TipoDeArchivo.esPermitido(Path.of(nombre))).isFalse();
    }

    @Test
    void pdfEImagenesVanAlNavegadorYWordExcelAlProgramaDelSistema() {
        assertThat(TipoDeArchivo.PDF.seAbreEnNavegador()).isTrue();
        assertThat(TipoDeArchivo.IMAGEN.seAbreEnNavegador()).isTrue();
        assertThat(TipoDeArchivo.WORD.seAbreEnNavegador()).isFalse();
        assertThat(TipoDeArchivo.EXCEL.seAbreEnNavegador()).isFalse();
    }

    @Test
    void generaLosPatronesParaElSelector() {
        assertThat(TipoDeArchivo.WORD.getPatrones()).containsExactly("*.docx", "*.doc");
        assertThat(TipoDeArchivo.extensionesPermitidas()).contains(".pdf", ".xls", ".webp");
    }
}
