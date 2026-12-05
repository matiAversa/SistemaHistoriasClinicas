package com.example.SistemaHistoriasClinicas.Adjuntos;

import java.io.IOException;
import java.nio.file.Path;

/** Abre un archivo adjunto para que el usuario lo vea. */
public interface AbridorDeArchivos {

    /**
     * Abre el archivo: PDF e imágenes en el navegador predeterminado; Word y Excel
     * con el programa que el sistema tenga asociado. Puede tardar unos segundos,
     * así que no se debe llamar desde el hilo de JavaFX.
     *
     * @throws IOException si el archivo no existe o no se encontró con qué abrirlo
     */
    void abrir(Path archivo) throws IOException;
}
