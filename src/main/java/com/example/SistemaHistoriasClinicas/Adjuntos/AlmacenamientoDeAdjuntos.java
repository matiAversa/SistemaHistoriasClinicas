package com.example.SistemaHistoriasClinicas.Adjuntos;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;

/**
 * Guarda copias de los archivos adjuntos en la carpeta de la aplicación
 * (por defecto DataBaseSQLite/adjuntos), una subcarpeta por consulta.
 */
@Component
public class AlmacenamientoDeAdjuntos {

    private final Path carpetaBase;

    public AlmacenamientoDeAdjuntos(@Value("${app.adjuntos.directorio:./DataBaseSQLite/adjuntos}") String carpetaBase) {
        this.carpetaBase = Path.of(carpetaBase).toAbsolutePath().normalize();
    }

    public Path getCarpetaBase() {
        return carpetaBase;
    }

    /**
     * Copia el archivo a la carpeta de la consulta y devuelve la ruta de la copia
     * relativa a la carpeta base (con "/" como separador, para que sirva en
     * cualquier sistema operativo).
     */
    public String copiar(Path origen, Integer consultaId, int orden) {
        String carpetaConsulta = "consulta-" + consultaId;
        // El orden evita choques entre archivos distintos con el mismo nombre.
        String nombreDestino = orden + "-" + nombreSeguro(origen.getFileName().toString());
        Path destino = carpetaBase.resolve(carpetaConsulta).resolve(nombreDestino);
        try {
            Files.createDirectories(destino.getParent());
            Files.copy(origen, destino, StandardCopyOption.REPLACE_EXISTING);
        } catch (IOException e) {
            throw new UncheckedIOException("No se pudo copiar el archivo " + origen, e);
        }
        return carpetaConsulta + "/" + nombreDestino;
    }

    public Path resolver(String rutaRelativa) {
        Path ruta = carpetaBase.resolve(rutaRelativa).normalize();
        if (!ruta.startsWith(carpetaBase)) {
            throw new IllegalArgumentException("Ruta de adjunto inválida: " + rutaRelativa);
        }
        return ruta;
    }

    /** Borra una copia (se usa para deshacer cuando falla el guardado de la consulta). */
    public void borrar(String rutaRelativa) {
        try {
            Path ruta = resolver(rutaRelativa);
            Files.deleteIfExists(ruta);
            Path carpeta = ruta.getParent();
            if (carpeta != null && !carpeta.equals(carpetaBase)) {
                try (var contenido = Files.list(carpeta)) {
                    if (contenido.findAny().isEmpty()) {
                        Files.deleteIfExists(carpeta);
                    }
                }
            }
        } catch (IOException | RuntimeException e) {
            // Si no se puede borrar queda un archivo huérfano, pero no se pierde información.
        }
    }

    private static String nombreSeguro(String nombre) {
        // Caracteres no válidos en Windows, macOS o Linux.
        String limpio = nombre.replaceAll("[\\\\/:*?\"<>|\\p{Cntrl}]", "_").trim();
        return limpio.isEmpty() ? "archivo" : limpio;
    }
}
