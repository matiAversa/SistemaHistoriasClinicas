package com.example.SistemaHistoriasClinicas.Sistema;

import java.nio.file.Path;
import java.util.Map;

/**
 * Carpeta donde la app guarda todo: base de datos, adjuntos, licencia y registros.
 *
 * <ul>
 *   <li>App instalada en Windows: {@code C:\SistemaHistoriasClinicas\Datos} (en el disco
 *       del sistema). El programa se instala en Archivos de programa; los datos no
 *       dependen de dónde esté el programa.</li>
 *   <li>App instalada en Linux o macOS: {@code ~/SistemaHistoriasClinicas} (un usuario
 *       común no puede crear carpetas en la raíz "/").</li>
 *   <li>Desarrollo ({@code ./mvnw javafx:run}): {@code DataBaseSQLite} del proyecto.</li>
 * </ul>
 * Siempre se puede forzar con {@code -Dapp.datos=<carpeta>}.
 */
public final class UbicacionDeDatos {

    public static final String CARPETA = "SistemaHistoriasClinicas";

    private UbicacionDeDatos() {
    }

    public static Path resolver() {
        return resolver(System.getProperties().entrySet().stream()
                        .collect(java.util.stream.Collectors.toMap(
                                e -> String.valueOf(e.getKey()), e -> String.valueOf(e.getValue()))),
                System.getenv(), SistemaOperativo.actual());
    }

    /**
     * @param propiedades propiedades del sistema (app.datos, jpackage.app-path, user.home)
     * @param entorno     variables de entorno (SystemDrive en Windows)
     */
    static Path resolver(Map<String, String> propiedades, Map<String, String> entorno, SistemaOperativo sistema) {
        String forzada = propiedades.get("app.datos");
        if (forzada != null && !forzada.isBlank()) {
            return Path.of(forzada).toAbsolutePath().normalize();
        }

        // El lanzador que genera jpackage define esta propiedad: la app está instalada.
        boolean instalada = propiedades.containsKey("jpackage.app-path");
        if (!instalada) {
            return Path.of("DataBaseSQLite").toAbsolutePath().normalize();
        }

        if (sistema == SistemaOperativo.WINDOWS) {
            String disco = entorno.getOrDefault("SystemDrive", "C:");
            return Path.of(disco + "\\", CARPETA, "Datos");
        }
        return Path.of(propiedades.getOrDefault("user.home", "."), CARPETA).toAbsolutePath().normalize();
    }
}
