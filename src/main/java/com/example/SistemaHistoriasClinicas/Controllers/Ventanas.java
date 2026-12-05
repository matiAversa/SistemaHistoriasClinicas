package com.example.SistemaHistoriasClinicas.Controllers;

import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.stage.Stage;

/** Cambio de pantalla dentro de la misma ventana. */
public final class Ventanas {

    private Ventanas() {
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
        ventana.setTitle(titulo);
        if (!ventana.isShowing()) {
            ventana.show();
        }
    }
}
