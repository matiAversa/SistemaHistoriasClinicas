package com.example.SistemaHistoriasClinicas.Adjuntos;

import java.nio.file.Path;
import java.util.List;
import java.util.Locale;
import java.util.Optional;

/**
 * Tipos de archivo que se pueden adjuntar a una consulta y cómo se abren.
 * PDF e imágenes se abren en el navegador predeterminado (funciona sin internet);
 * Word y Excel no los muestra ningún navegador, así que se abren con el programa
 * que el sistema tenga asociado.
 */
public enum TipoDeArchivo {

    PDF("PDF", true, "pdf"),
    IMAGEN("Imágenes", true, "jpg", "jpeg", "png", "gif", "bmp", "webp"),
    WORD("Word", false, "docx", "doc"),
    EXCEL("Excel", false, "xlsx", "xls");

    private final String descripcion;
    private final boolean seAbreEnNavegador;
    private final List<String> extensiones;

    TipoDeArchivo(String descripcion, boolean seAbreEnNavegador, String... extensiones) {
        this.descripcion = descripcion;
        this.seAbreEnNavegador = seAbreEnNavegador;
        this.extensiones = List.of(extensiones);
    }

    public String getDescripcion() {
        return descripcion;
    }

    public boolean seAbreEnNavegador() {
        return seAbreEnNavegador;
    }

    public List<String> getExtensiones() {
        return extensiones;
    }

    /** Patrones para el selector de archivos, por ejemplo "*.pdf". */
    public List<String> getPatrones() {
        return extensiones.stream().map(extension -> "*." + extension).toList();
    }

    public static Optional<TipoDeArchivo> de(Path archivo) {
        return de(archivo.getFileName() == null ? "" : archivo.getFileName().toString());
    }

    public static Optional<TipoDeArchivo> de(String nombreArchivo) {
        int punto = nombreArchivo.lastIndexOf('.');
        if (punto < 0 || punto == nombreArchivo.length() - 1) {
            return Optional.empty();
        }
        String extension = nombreArchivo.substring(punto + 1).toLowerCase(Locale.ROOT);
        for (TipoDeArchivo tipo : values()) {
            if (tipo.extensiones.contains(extension)) {
                return Optional.of(tipo);
            }
        }
        return Optional.empty();
    }

    public static boolean esPermitido(Path archivo) {
        return de(archivo).isPresent();
    }

    /** Todas las extensiones permitidas, para mostrarlas al usuario. */
    public static String extensionesPermitidas() {
        StringBuilder texto = new StringBuilder();
        for (TipoDeArchivo tipo : values()) {
            for (String extension : tipo.extensiones) {
                if (!texto.isEmpty()) {
                    texto.append(", ");
                }
                texto.append('.').append(extension);
            }
        }
        return texto.toString();
    }
}
