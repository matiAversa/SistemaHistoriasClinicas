package com.example.SistemaHistoriasClinicas.Sistema;

import org.junit.jupiter.api.Test;

import java.nio.file.Path;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

class UbicacionDeDatosTest {

    private static final Map<String, String> INSTALADA_LINUX = Map.of(
            "jpackage.app-path", "/opt/historias-clinicas/bin/Historias Clínicas",
            "user.home", "/home/ana");

    @Test
    void enDesarrolloUsaLaCarpetaDelProyecto() {
        Path datos = UbicacionDeDatos.resolver(Map.of("user.home", "/home/ana"), Map.of(), SistemaOperativo.LINUX);

        assertThat(datos).isEqualTo(Path.of("DataBaseSQLite").toAbsolutePath());
    }

    @Test
    void instaladaEnWindowsUsaLaRaizDelDiscoDelSistema() {
        Path datos = UbicacionDeDatos.resolver(
                Map.of("jpackage.app-path", "C:\\Program Files\\Historias Clínicas\\Historias Clínicas.exe"),
                Map.of("SystemDrive", "D:"), SistemaOperativo.WINDOWS);

        assertThat(datos).isEqualTo(Path.of("D:\\", "SistemaHistoriasClinicas", "Datos"));
    }

    @Test
    void instaladaEnWindowsSinSystemDriveUsaC() {
        Path datos = UbicacionDeDatos.resolver(Map.of("jpackage.app-path", "x"), Map.of(), SistemaOperativo.WINDOWS);

        assertThat(datos).isEqualTo(Path.of("C:\\", "SistemaHistoriasClinicas", "Datos"));
    }

    @Test
    void instaladaEnLinuxOMacUsaLaCarpetaPersonal() {
        assertThat(UbicacionDeDatos.resolver(INSTALADA_LINUX, Map.of(), SistemaOperativo.LINUX))
                .isEqualTo(Path.of("/home/ana/SistemaHistoriasClinicas"));
        assertThat(UbicacionDeDatos.resolver(
                Map.of("jpackage.app-path", "/Applications/x", "user.home", "/Users/ana"), Map.of(),
                SistemaOperativo.MAC))
                .isEqualTo(Path.of("/Users/ana/SistemaHistoriasClinicas"));
    }

    @Test
    void sePuedeForzarConAppDatos() {
        Map<String, String> propiedades = new java.util.HashMap<>(INSTALADA_LINUX);
        propiedades.put("app.datos", "/mnt/respaldo/historias");

        assertThat(UbicacionDeDatos.resolver(propiedades, Map.of(), SistemaOperativo.LINUX))
                .isEqualTo(Path.of("/mnt/respaldo/historias"));
    }
}
