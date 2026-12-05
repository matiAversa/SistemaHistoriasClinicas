package com.example.SistemaHistoriasClinicas;

/**
 * Punto de entrada de la app instalada (jpackage).
 *
 * <p>Java no deja arrancar directamente una clase que extiende
 * javafx.application.Application cuando JavaFX está en el classpath ("JavaFX
 * runtime components are missing"). Esta clase intermedia evita ese control.
 */
public final class Lanzador {

    private Lanzador() {
    }

    public static void main(String[] args) {
        Main.main(args);
    }
}
