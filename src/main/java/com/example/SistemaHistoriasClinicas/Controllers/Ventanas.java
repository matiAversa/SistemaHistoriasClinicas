package com.example.SistemaHistoriasClinicas.Controllers;

import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.stage.Stage;

/** Cambio de pantalla dentro de la misma ventana. */
public final class Ventanas {

    public static final String TITULO_INICIO = "Sistema de Historias Clínicas";

    /** Cliente de la licencia activa; se muestra en el título de las pantallas (salvo Inicio). */
    private static volatile String licenciatario;

    private Ventanas() {
    }

    public static void setLicenciatario(String cliente) {
        licenciatario = cliente == null || cliente.isBlank() ? null : cliente;
    }

    public static String getLicenciatario() {
        return licenciatario;
    }

    /**
     * Muestra otra pantalla en la ventana sin tocar su tamaño, su posición ni si
     * está maximizada: solo se reemplaza el contenido de la escena actual.
     */
    public static void mostrar(Stage ventana, Parent pantalla, String titulo) {
        Scene escena = ventana.getScene();
        if (escena == null) {
            ventana.setScene(new Scene(pantalla));
        } else {
            escena.setRoot(pantalla);
        }
        ventana.setTitle(tituloCompleto(titulo));
        if (!ventana.isShowing()) {
            ventana.show();
        }
    }

    /** En Inicio el licenciatario se muestra al pie; en las demás pantallas, en el título. */
    static String tituloCompleto(String titulo) {
        String cliente = licenciatario;
        if (cliente == null || TITULO_INICIO.equals(titulo)) {
            return titulo;
        }
        return titulo + " — Licenciado a: " + cliente;
    }
}
