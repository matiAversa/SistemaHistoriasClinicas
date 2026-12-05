package com.example.SistemaHistoriasClinicas.Soporte;

import javafx.application.Platform;
import org.junit.jupiter.api.Assumptions;

import java.util.concurrent.Callable;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.TimeUnit;

/**
 * Arranca el toolkit de JavaFX una sola vez y permite ejecutar código en su hilo
 * esperando el resultado. Si no hay entorno gráfico, los tests de vistas se saltean.
 */
public final class Fx {

    private static final boolean DISPONIBLE = iniciar();

    private Fx() {
    }

    private static boolean iniciar() {
        try {
            Platform.startup(() -> {
            });
        } catch (IllegalStateException yaIniciado) {
            // El toolkit ya estaba corriendo.
        } catch (Throwable sinEntornoGrafico) {
            return false;
        }
        Platform.setImplicitExit(false);
        return true;
    }

    public static void asumirDisponible() {
        Assumptions.assumeTrue(DISPONIBLE, "JavaFX no está disponible (¿sin entorno gráfico?)");
    }

    public static void ejecutar(Runnable accion) {
        obtener(() -> {
            accion.run();
            return null;
        });
    }

    public static <T> T obtener(Callable<T> accion) {
        CompletableFuture<T> resultado = new CompletableFuture<>();
        Platform.runLater(() -> {
            try {
                resultado.complete(accion.call());
            } catch (Throwable error) {
                resultado.completeExceptionally(error);
            }
        });
        try {
            return resultado.get(20, TimeUnit.SECONDS);
        } catch (ExecutionException e) {
            Throwable causa = e.getCause();
            if (causa instanceof RuntimeException runtime) {
                throw runtime;
            }
            if (causa instanceof Error error) {
                throw error;
            }
            throw new RuntimeException(causa);
        } catch (Exception e) {
            throw new RuntimeException("Falló la ejecución en el hilo de JavaFX", e);
        }
    }
}
