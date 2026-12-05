package com.example.SistemaHistoriasClinicas.Adjuntos;

import org.springframework.stereotype.Component;

import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.Charset;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;

/** Ejecuta programas del sistema operativo. Separado para poder simularlo en los tests. */
@Component
public class EjecutorDeComandos {

    private static final long ESPERA_MAXIMA_SEGUNDOS = 10;

    /**
     * Ejecuta el comando, espera a que termine y devuelve lo que imprimió si
     * terminó bien (código 0). Vacío si no se pudo ejecutar o falló.
     */
    public Optional<String> leerSalida(List<String> comando) {
        try {
            Process proceso = new ProcessBuilder(comando)
                    .redirectError(ProcessBuilder.Redirect.DISCARD)
                    .start();
            proceso.getOutputStream().close();
            CompletableFuture<String> salida = CompletableFuture.supplyAsync(() -> leerTodo(proceso.getInputStream()));
            if (!proceso.waitFor(ESPERA_MAXIMA_SEGUNDOS, TimeUnit.SECONDS)) {
                proceso.destroy();
                return Optional.empty();
            }
            String texto = salida.get(ESPERA_MAXIMA_SEGUNDOS, TimeUnit.SECONDS);
            return proceso.exitValue() == 0 ? Optional.of(texto) : Optional.empty();
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            return Optional.empty();
        } catch (Exception e) {
            return Optional.empty();
        }
    }

    /** Inicia el programa sin esperar a que termine (por ejemplo un navegador). */
    public boolean lanzar(List<String> comando) {
        try {
            new ProcessBuilder(comando)
                    .redirectOutput(ProcessBuilder.Redirect.DISCARD)
                    .redirectError(ProcessBuilder.Redirect.DISCARD)
                    .start()
                    .getOutputStream()
                    .close();
            return true;
        } catch (IOException e) {
            return false;
        }
    }

    /** Indica si el programa está instalado (en el PATH o como ruta absoluta). */
    public boolean existe(String programa) {
        Path ruta = Path.of(programa);
        if (ruta.isAbsolute()) {
            return Files.isRegularFile(ruta);
        }
        String path = System.getenv("PATH");
        if (path == null) {
            return false;
        }
        for (String carpeta : path.split(File.pathSeparator)) {
            if (!carpeta.isBlank() && Files.isExecutable(Path.of(carpeta, programa))) {
                return true;
            }
        }
        return false;
    }

    public Optional<String> leerArchivo(Path archivo) {
        try {
            return Optional.of(Files.readString(archivo));
        } catch (IOException | RuntimeException e) {
            return Optional.empty();
        }
    }

    private static String leerTodo(InputStream entrada) {
        try (entrada) {
            return new String(entrada.readAllBytes(), Charset.defaultCharset());
        } catch (IOException e) {
            return "";
        }
    }
}
