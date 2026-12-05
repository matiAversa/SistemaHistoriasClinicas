package com.example.SistemaHistoriasClinicas.Adjuntos;

import com.example.SistemaHistoriasClinicas.Sistema.EjecutorDeComandos;
import com.example.SistemaHistoriasClinicas.Sistema.SistemaOperativo;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.NoSuchFileException;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * Verifica qué comandos se ejecutan en cada sistema operativo, sin abrir nada de
 * verdad: el ejecutor está simulado.
 */
class AbridorDeArchivosDelSistemaTest {

    /** Ejecutor simulado: responde lo configurado y registra lo que se pidió. */
    static class EjecutorSimulado extends EjecutorDeComandos {
        final Map<List<String>, String> salidas = new HashMap<>();
        final Set<String> programasInstalados = new HashSet<>();
        final Set<List<String>> lanzamientosQueFallan = new HashSet<>();
        final List<List<String>> ejecutados = new ArrayList<>();
        final List<List<String>> lanzados = new ArrayList<>();
        boolean todoComandoEsperadoFunciona = false;

        @Override
        public Optional<String> leerSalida(List<String> comando) {
            ejecutados.add(comando);
            if (salidas.containsKey(comando)) {
                return Optional.of(salidas.get(comando));
            }
            return todoComandoEsperadoFunciona ? Optional.of("") : Optional.empty();
        }

        @Override
        public boolean lanzar(List<String> comando) {
            lanzados.add(comando);
            return !lanzamientosQueFallan.contains(comando);
        }

        @Override
        public boolean existe(String programa) {
            return programasInstalados.contains(programa);
        }
    }

    @TempDir
    Path temporal;

    private Path crear(String nombre) throws IOException {
        return Files.writeString(temporal.resolve(nombre), "x");
    }

    // ------------------------------------------------------------------- Linux

    @Nested
    class EnLinux {

        @Test
        void abreElPdfEnElNavegadorPredeterminadoConGtkLaunch() throws IOException {
            EjecutorSimulado ejecutor = new EjecutorSimulado();
            ejecutor.salidas.put(List.of("xdg-settings", "get", "default-web-browser"), "google-chrome.desktop\n");
            ejecutor.programasInstalados.add("gtk-launch");
            Path pdf = crear("informe.pdf");
            ejecutor.salidas.put(List.of("gtk-launch", "google-chrome.desktop", pdf.toUri().toString()), "");

            new AbridorDeArchivosDelSistema(ejecutor, SistemaOperativo.LINUX).abrir(pdf);

            assertThat(ejecutor.ejecutados)
                    .contains(List.of("gtk-launch", "google-chrome.desktop", pdf.toUri().toString()))
                    .noneMatch(comando -> comando.get(0).equals("xdg-open"));
        }

        @Test
        void sinNavegadorPredeterminadoUsaUnNavegadorInstalado() throws IOException {
            EjecutorSimulado ejecutor = new EjecutorSimulado();
            ejecutor.programasInstalados.add("firefox");
            Path imagen = crear("foto.png");

            new AbridorDeArchivosDelSistema(ejecutor, SistemaOperativo.LINUX).abrir(imagen);

            assertThat(ejecutor.lanzados).containsExactly(List.of("firefox", imagen.toUri().toString()));
        }

        @Test
        void abreWordConElProgramaDelSistema() throws IOException {
            EjecutorSimulado ejecutor = new EjecutorSimulado();
            Path word = crear("carta.docx");
            ejecutor.salidas.put(List.of("xdg-open", word.toString()), "");

            new AbridorDeArchivosDelSistema(ejecutor, SistemaOperativo.LINUX).abrir(word);

            assertThat(ejecutor.ejecutados).containsExactly(List.of("xdg-open", word.toString()));
            assertThat(ejecutor.lanzados).isEmpty();
        }

        @Test
        void avisaSiNoHayNingunNavegador() throws IOException {
            EjecutorSimulado ejecutor = new EjecutorSimulado();
            Path pdf = crear("informe.pdf");

            assertThatThrownBy(() -> new AbridorDeArchivosDelSistema(ejecutor, SistemaOperativo.LINUX).abrir(pdf))
                    .isInstanceOf(IOException.class)
                    .hasMessageContaining("navegador");
        }
    }

    // ----------------------------------------------------------------- Windows

    @Nested
    class EnWindows {

        private static final List<String> CONSULTA_PROG_ID = List.of("reg", "query",
                "HKCU\\Software\\Microsoft\\Windows\\Shell\\Associations\\UrlAssociations\\http\\UserChoice",
                "/v", "ProgId");

        @Test
        void abreElPdfConElNavegadorDelRegistro() throws IOException {
            EjecutorSimulado ejecutor = new EjecutorSimulado();
            ejecutor.salidas.put(CONSULTA_PROG_ID, """

                    HKEY_CURRENT_USER\\Software\\Microsoft\\Windows\\Shell\\Associations\\UrlAssociations\\http\\UserChoice
                        ProgId    REG_SZ    ChromeHTML
                    """);
            ejecutor.salidas.put(List.of("reg", "query", "HKCR\\ChromeHTML\\shell\\open\\command", "/ve"), """

                    HKEY_CLASSES_ROOT\\ChromeHTML\\shell\\open\\command
                        (Predeterminado)    REG_SZ    "C:\\Program Files\\Google\\Chrome\\Application\\chrome.exe" --single-argument %1
                    """);
            Path pdf = crear("informe.pdf");

            new AbridorDeArchivosDelSistema(ejecutor, SistemaOperativo.WINDOWS).abrir(pdf);

            assertThat(ejecutor.lanzados).containsExactly(List.of(
                    "C:\\Program Files\\Google\\Chrome\\Application\\chrome.exe", pdf.toUri().toString()));
        }

        @Test
        void sinDatosEnElRegistroUsaEdge() throws IOException {
            EjecutorSimulado ejecutor = new EjecutorSimulado();
            Path pdf = crear("informe.pdf");
            ejecutor.salidas.put(List.of("cmd", "/c", "start", "", "msedge", pdf.toUri().toString()), "");

            new AbridorDeArchivosDelSistema(ejecutor, SistemaOperativo.WINDOWS).abrir(pdf);

            assertThat(ejecutor.ejecutados).contains(List.of("cmd", "/c", "start", "", "msedge", pdf.toUri().toString()));
        }

        @Test
        void abreExcelConElProgramaDelSistema() throws IOException {
            EjecutorSimulado ejecutor = new EjecutorSimulado();
            Path excel = crear("planilla.xls");
            ejecutor.salidas.put(List.of("rundll32", "url.dll,FileProtocolHandler", excel.toString()), "");

            new AbridorDeArchivosDelSistema(ejecutor, SistemaOperativo.WINDOWS).abrir(excel);

            assertThat(ejecutor.ejecutados)
                    .containsExactly(List.of("rundll32", "url.dll,FileProtocolHandler", excel.toString()));
        }
    }

    // ------------------------------------------------------------------- macOS

    @Nested
    class EnMac {

        private static final List<String> CONSULTA_HANDLERS = List.of("defaults", "read",
                "com.apple.LaunchServices/com.apple.launchservices.secure", "LSHandlers");

        @Test
        void abreElPdfConElNavegadorPredeterminado() throws IOException {
            EjecutorSimulado ejecutor = new EjecutorSimulado();
            ejecutor.salidas.put(CONSULTA_HANDLERS, """
                    (
                            {
                            LSHandlerContentType = "public.html";
                            LSHandlerRoleAll = "com.google.chrome";
                        },
                            {
                            LSHandlerRoleAll = "com.google.chrome";
                            LSHandlerURLScheme = http;
                        }
                    )
                    """);
            Path pdf = crear("informe.pdf");
            ejecutor.salidas.put(List.of("open", "-b", "com.google.chrome", pdf.toString()), "");

            new AbridorDeArchivosDelSistema(ejecutor, SistemaOperativo.MAC).abrir(pdf);

            assertThat(ejecutor.ejecutados).contains(List.of("open", "-b", "com.google.chrome", pdf.toString()));
        }

        @Test
        void sinConfiguracionUsaSafari() throws IOException {
            EjecutorSimulado ejecutor = new EjecutorSimulado();
            Path pdf = crear("informe.pdf");
            ejecutor.salidas.put(List.of("open", "-a", "Safari", pdf.toString()), "");

            new AbridorDeArchivosDelSistema(ejecutor, SistemaOperativo.MAC).abrir(pdf);

            assertThat(ejecutor.ejecutados).contains(List.of("open", "-a", "Safari", pdf.toString()));
        }

        @Test
        void abreWordConElProgramaDelSistema() throws IOException {
            EjecutorSimulado ejecutor = new EjecutorSimulado();
            Path word = crear("carta.doc");
            ejecutor.salidas.put(List.of("open", word.toString()), "");

            new AbridorDeArchivosDelSistema(ejecutor, SistemaOperativo.MAC).abrir(word);

            assertThat(ejecutor.ejecutados).containsExactly(List.of("open", word.toString()));
        }
    }

    // ------------------------------------------------------------------ comunes

    @Test
    void unArchivoQueNoExisteNoSeIntentaAbrir() {
        EjecutorSimulado ejecutor = new EjecutorSimulado();
        ejecutor.todoComandoEsperadoFunciona = true;

        assertThatThrownBy(() -> new AbridorDeArchivosDelSistema(ejecutor, SistemaOperativo.LINUX)
                .abrir(temporal.resolve("no-existe.pdf")))
                .isInstanceOf(NoSuchFileException.class);
        assertThat(ejecutor.ejecutados).isEmpty();
        assertThat(ejecutor.lanzados).isEmpty();
    }

    // ---------------------------------------------- interpretación de salidas

    @Test
    void leeValoresDelRegistroEnCualquierIdioma() {
        assertThat(AbridorDeArchivosDelSistema.valorDelRegistro("    ProgId    REG_SZ    MSEdgeHTM\r\n"))
                .contains("MSEdgeHTM");
        assertThat(AbridorDeArchivosDelSistema.valorDelRegistro("    (Default)    REG_EXPAND_SZ    \"C:\\a b\\x.exe\" %1"))
                .contains("\"C:\\a b\\x.exe\" %1");
        assertThat(AbridorDeArchivosDelSistema.valorDelRegistro("ERROR: no se encontró")).isEmpty();
    }

    @Test
    void obtieneElEjecutableDelComandoDelRegistro() {
        assertThat(AbridorDeArchivosDelSistema.ejecutableDeComando(
                "\"C:\\Program Files (x86)\\Microsoft\\Edge\\Application\\msedge.exe\" --single-argument %1"))
                .contains("C:\\Program Files (x86)\\Microsoft\\Edge\\Application\\msedge.exe");
        assertThat(AbridorDeArchivosDelSistema.ejecutableDeComando("C:\\Firefox\\firefox.exe -osint -url \"%1\""))
                .contains("C:\\Firefox\\firefox.exe");
    }

    @Test
    void ignoraManejadoresDeMacQueNoSonDeHttp() {
        String salida = """
                (
                        {
                        LSHandlerRoleAll = "com.apple.mail";
                        LSHandlerURLScheme = mailto;
                    },
                        {
                        LSHandlerRoleAll = "org.mozilla.firefox";
                        LSHandlerURLScheme = https;
                    }
                )
                """;

        assertThat(AbridorDeArchivosDelSistema.navegadorPredeterminadoMac(salida)).contains("org.mozilla.firefox");
        assertThat(AbridorDeArchivosDelSistema.navegadorPredeterminadoMac("()")).isEmpty();
    }

    @Test
    void leeElComandoDeUnArchivoDeEscritorio() {
        String snapFirefox = """
                [Desktop Action new-window]
                Exec=/snap/bin/firefox --new-window %u

                [Desktop Entry]
                Name=Firefox
                Exec=env BAMF_DESKTOP_FILE_HINT=/var/lib/snapd/desktop/applications/firefox_firefox.desktop /snap/bin/firefox %u
                """;

        assertThat(AbridorDeArchivosDelSistema.comandoDeArchivoDeEscritorio(snapFirefox)).contains(List.of(
                "env", "BAMF_DESKTOP_FILE_HINT=/var/lib/snapd/desktop/applications/firefox_firefox.desktop",
                "/snap/bin/firefox"));

        assertThat(AbridorDeArchivosDelSistema.comandoDeArchivoDeEscritorio("""
                [Desktop Entry]
                Exec="/opt/Mi Navegador/navegador" --flag %U
                """)).contains(List.of("/opt/Mi Navegador/navegador", "--flag"));

        assertThat(AbridorDeArchivosDelSistema.comandoDeArchivoDeEscritorio("[Desktop Entry]\nName=x")).isEmpty();
    }
}
