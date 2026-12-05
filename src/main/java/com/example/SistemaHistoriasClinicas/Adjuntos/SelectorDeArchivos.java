package com.example.SistemaHistoriasClinicas.Adjuntos;

import javafx.stage.FileChooser;
import javafx.stage.Window;
import org.springframework.stereotype.Component;

import java.io.File;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/** Abre la ventana de archivos del sistema para elegir uno o varios adjuntos. */
@Component
public class SelectorDeArchivos {

    public List<Path> elegirAdjuntos(Window ventana) {
        FileChooser selector = new FileChooser();
        selector.setTitle("Adjuntar archivos");

        List<String> todos = new ArrayList<>();
        for (TipoDeArchivo tipo : TipoDeArchivo.values()) {
            todos.addAll(tipo.getPatrones());
        }
        selector.getExtensionFilters().add(new FileChooser.ExtensionFilter("Archivos permitidos", todos));
        for (TipoDeArchivo tipo : TipoDeArchivo.values()) {
            selector.getExtensionFilters().add(new FileChooser.ExtensionFilter(tipo.getDescripcion(), tipo.getPatrones()));
        }

        List<File> elegidos = selector.showOpenMultipleDialog(ventana);
        if (elegidos == null) {
            return List.of();
        }
        return elegidos.stream().map(File::toPath).toList();
    }

    /** Para la pantalla de activación: elegir el archivo .lic que entregó el vendedor. */
    public Optional<Path> elegirLicencia(Window ventana) {
        FileChooser selector = new FileChooser();
        selector.setTitle("Cargar archivo de licencia");
        selector.getExtensionFilters().add(new FileChooser.ExtensionFilter("Licencia (*.lic)", "*.lic"));
        File elegido = selector.showOpenDialog(ventana);
        return Optional.ofNullable(elegido).map(File::toPath);
    }
}
