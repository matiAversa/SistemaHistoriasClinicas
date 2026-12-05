package com.example.SistemaHistoriasClinicas.Alertas;

import javafx.scene.control.Alert;

public class AlertClass {

    /**
     * Muestra el mensaje al usuario. Se puede reemplazar (por ejemplo en los tests)
     * para no abrir diálogos modales que bloquean el hilo de JavaFX.
     */
    @FunctionalInterface
    public interface Mostrador {
        void mostrar(Alert.AlertType tipo, String titulo, String mensaje);
    }

    private static final Mostrador MOSTRADOR_POR_DEFECTO = (tipo, titulo, mensaje) -> {
        Alert alerta = new Alert(tipo);
        alerta.setTitle(titulo);
        alerta.setHeaderText(null);
        alerta.setContentText(mensaje);
        alerta.showAndWait();
    };

    private static volatile Mostrador mostrador = MOSTRADOR_POR_DEFECTO;

    private AlertClass() {
    }

    public static void mostrarMensaje(String titulo, String mensaje) {
        mostrarMensaje(Alert.AlertType.INFORMATION, titulo, mensaje);
    }

    public static void mostrarMensaje(Alert.AlertType tipo, String titulo, String mensaje) {
        mostrador.mostrar(tipo, titulo, mensaje);
    }

    public static void setMostrador(Mostrador nuevoMostrador) {
        mostrador = nuevoMostrador == null ? MOSTRADOR_POR_DEFECTO : nuevoMostrador;
    }

    public static void restaurarMostradorPorDefecto() {
        mostrador = MOSTRADOR_POR_DEFECTO;
    }
}
