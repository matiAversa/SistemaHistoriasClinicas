package com.example.SistemaHistoriasClinicas.Adjuntos;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.NoSuchFileException;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Abre adjuntos en Windows, macOS y Linux.
 *
 * <p>PDF e imágenes se abren en el navegador predeterminado: no alcanza con pedirle
 * al sistema que "abra el archivo", porque eso usa el visor de PDF asociado (Adobe,
 * Evince, Vista previa...). Por eso se averigua cuál es el navegador predeterminado
 * y se le pasa el archivo. Todo es local: no necesita internet.
 */
@Component
public class AbridorDeArchivosDelSistema implements AbridorDeArchivos {

    public enum SistemaOperativo {
        WINDOWS, MAC, LINUX;

        public static SistemaOperativo actual() {
            String nombre = System.getProperty("os.name", "").toLowerCase(Locale.ROOT);
            if (nombre.contains("win")) {
                return WINDOWS;
            }
            if (nombre.contains("mac") || nombre.contains("darwin")) {
                return MAC;
            }
            return LINUX;
        }
    }

    private static final List<String> NAVEGADORES_LINUX = List.of(
            "google-chrome", "google-chrome-stable", "firefox", "chromium", "chromium-browser",
            "microsoft-edge", "brave-browser", "vivaldi", "opera"
    );

    private final EjecutorDeComandos ejecutor;
    private final SistemaOperativo sistema;

    @Autowired
    public AbridorDeArchivosDelSistema(EjecutorDeComandos ejecutor) {
        this(ejecutor, SistemaOperativo.actual());
    }

    AbridorDeArchivosDelSistema(EjecutorDeComandos ejecutor, SistemaOperativo sistema) {
        this.ejecutor = ejecutor;
        this.sistema = sistema;
    }

    @Override
    public void abrir(Path archivo) throws IOException {
        Path absoluto = archivo.toAbsolutePath().normalize();
        if (!Files.isRegularFile(absoluto)) {
            throw new NoSuchFileException(absoluto.toString());
        }
        boolean enNavegador = TipoDeArchivo.de(absoluto).map(TipoDeArchivo::seAbreEnNavegador).orElse(false);
        boolean abierto = enNavegador ? abrirEnNavegador(absoluto) : abrirConProgramaDelSistema(absoluto);
        if (!abierto) {
            throw new IOException(enNavegador
                    ? "No se encontró un navegador para abrir " + absoluto.getFileName()
                    : "No hay un programa instalado para abrir " + absoluto.getFileName());
        }
    }

    // ---------------------------------------------------------------- navegador

    boolean abrirEnNavegador(Path archivo) {
        String uri = archivo.toUri().toString();
        return switch (sistema) {
            case WINDOWS -> abrirEnNavegadorWindows(uri);
            case MAC -> abrirEnNavegadorMac(archivo);
            case LINUX -> abrirEnNavegadorLinux(uri);
        };
    }

    private boolean abrirEnNavegadorWindows(String uri) {
        Optional<String> ejecutable = ejecutor.leerSalida(List.of("reg", "query",
                        "HKCU\\Software\\Microsoft\\Windows\\Shell\\Associations\\UrlAssociations\\http\\UserChoice",
                        "/v", "ProgId"))
                .flatMap(AbridorDeArchivosDelSistema::valorDelRegistro)
                .flatMap(progId -> ejecutor.leerSalida(List.of("reg", "query",
                        "HKCR\\" + progId + "\\shell\\open\\command", "/ve")))
                .flatMap(AbridorDeArchivosDelSistema::valorDelRegistro)
                .flatMap(AbridorDeArchivosDelSistema::ejecutableDeComando);
        if (ejecutable.isPresent() && ejecutor.lanzar(List.of(ejecutable.get(), uri))) {
            return true;
        }
        // Edge viene instalado en todo Windows 10/11.
        return ejecutor.leerSalida(List.of("cmd", "/c", "start", "", "msedge", uri)).isPresent();
    }

    private boolean abrirEnNavegadorMac(Path archivo) {
        Optional<String> bundle = ejecutor.leerSalida(List.of("defaults", "read",
                        "com.apple.LaunchServices/com.apple.launchservices.secure", "LSHandlers"))
                .flatMap(AbridorDeArchivosDelSistema::navegadorPredeterminadoMac);
        if (bundle.isPresent()
                && ejecutor.leerSalida(List.of("open", "-b", bundle.get(), archivo.toString())).isPresent()) {
            return true;
        }
        // Sin configuración explícita, el navegador predeterminado de macOS es Safari.
        return ejecutor.leerSalida(List.of("open", "-a", "Safari", archivo.toString())).isPresent();
    }

    private boolean abrirEnNavegadorLinux(String uri) {
        Optional<String> escritorio = ejecutor.leerSalida(List.of("xdg-settings", "get", "default-web-browser"))
                .map(String::trim)
                .filter(id -> id.endsWith(".desktop"));
        if (escritorio.isPresent()) {
            if (ejecutor.existe("gtk-launch")
                    && ejecutor.leerSalida(List.of("gtk-launch", escritorio.get(), uri)).isPresent()) {
                return true;
            }
            Optional<List<String>> comando = buscarArchivoDeEscritorio(escritorio.get())
                    .flatMap(ejecutor::leerArchivo)
                    .flatMap(AbridorDeArchivosDelSistema::comandoDeArchivoDeEscritorio);
            if (comando.isPresent()) {
                List<String> completo = new ArrayList<>(comando.get());
                completo.add(uri);
                if (ejecutor.lanzar(completo)) {
                    return true;
                }
            }
        }
        for (String navegador : NAVEGADORES_LINUX) {
            if (ejecutor.existe(navegador) && ejecutor.lanzar(List.of(navegador, uri))) {
                return true;
            }
        }
        return false;
    }

    private Optional<Path> buscarArchivoDeEscritorio(String id) {
        String home = System.getProperty("user.home", "");
        Set<String> carpetas = new LinkedHashSet<>();
        String datosUsuario = System.getenv("XDG_DATA_HOME");
        carpetas.add(datosUsuario == null || datosUsuario.isBlank() ? home + "/.local/share" : datosUsuario);
        String datosSistema = System.getenv("XDG_DATA_DIRS");
        if (datosSistema == null || datosSistema.isBlank()) {
            datosSistema = "/usr/local/share:/usr/share";
        }
        carpetas.addAll(List.of(datosSistema.split(":")));
        carpetas.add("/var/lib/snapd/desktop");
        carpetas.add("/var/lib/flatpak/exports/share");
        carpetas.add(home + "/.local/share/flatpak/exports/share");
        for (String carpeta : carpetas) {
            if (carpeta.isBlank()) {
                continue;
            }
            Path candidato = Path.of(carpeta, "applications", id);
            if (Files.isRegularFile(candidato)) {
                return Optional.of(candidato);
            }
        }
        return Optional.empty();
    }

    // -------------------------------------------------------- programa del sistema

    boolean abrirConProgramaDelSistema(Path archivo) {
        String ruta = archivo.toString();
        return switch (sistema) {
            case WINDOWS -> ejecutor.leerSalida(List.of("rundll32", "url.dll,FileProtocolHandler", ruta)).isPresent();
            case MAC -> ejecutor.leerSalida(List.of("open", ruta)).isPresent();
            case LINUX -> ejecutor.leerSalida(List.of("xdg-open", ruta)).isPresent()
                    || ejecutor.leerSalida(List.of("gio", "open", ruta)).isPresent();
        };
    }

    // ------------------------------------------------- interpretación de salidas

    /** Valor de una salida de "reg query", por ejemplo "ProgId    REG_SZ    ChromeHTML". */
    static Optional<String> valorDelRegistro(String salida) {
        Matcher m = Pattern.compile("REG_(?:EXPAND_)?SZ\\s+(.+)").matcher(salida);
        return m.find() ? Optional.of(m.group(1).trim()).filter(valor -> !valor.isEmpty()) : Optional.empty();
    }

    /** Ejecutable de un comando del registro, por ejemplo "\"C:\\...\\chrome.exe\" --single-argument %1". */
    static Optional<String> ejecutableDeComando(String comando) {
        String texto = comando.trim();
        if (texto.startsWith("\"")) {
            int cierre = texto.indexOf('"', 1);
            return cierre > 1 ? Optional.of(texto.substring(1, cierre)) : Optional.empty();
        }
        int exe = texto.toLowerCase(Locale.ROOT).indexOf(".exe");
        if (exe > 0) {
            return Optional.of(texto.substring(0, exe + 4));
        }
        int espacio = texto.indexOf(' ');
        String ejecutable = espacio > 0 ? texto.substring(0, espacio) : texto;
        return ejecutable.isEmpty() ? Optional.empty() : Optional.of(ejecutable);
    }

    /** Bundle id del navegador para "http" en la salida de "defaults read ... LSHandlers". */
    static Optional<String> navegadorPredeterminadoMac(String lsHandlers) {
        Pattern esquema = Pattern.compile("LSHandlerURLScheme\\s*=\\s*\"?https?\"?\\s*;");
        Pattern rol = Pattern.compile("LSHandlerRoleAll\\s*=\\s*\"?([^\";\\s]+)\"?\\s*;");
        for (String bloque : lsHandlers.split("}")) {
            if (esquema.matcher(bloque).find()) {
                Matcher m = rol.matcher(bloque);
                if (m.find()) {
                    return Optional.of(m.group(1));
                }
            }
        }
        return Optional.empty();
    }

    /** Comando de la línea Exec= de un archivo .desktop, sin los códigos %u, %F, etc. */
    static Optional<List<String>> comandoDeArchivoDeEscritorio(String contenido) {
        boolean enEntradaPrincipal = false;
        for (String linea : contenido.split("\\R")) {
            String limpia = linea.trim();
            if (limpia.startsWith("[")) {
                enEntradaPrincipal = limpia.equals("[Desktop Entry]");
                continue;
            }
            if (enEntradaPrincipal && limpia.startsWith("Exec=")) {
                List<String> partes = new ArrayList<>();
                for (String parte : separarArgumentos(limpia.substring("Exec=".length()))) {
                    if (!parte.matches("%[a-zA-Z]")) {
                        partes.add(parte.replace("%%", "%"));
                    }
                }
                return partes.isEmpty() ? Optional.empty() : Optional.of(partes);
            }
        }
        return Optional.empty();
    }

    private static List<String> separarArgumentos(String texto) {
        List<String> partes = new ArrayList<>();
        StringBuilder actual = new StringBuilder();
        boolean entreComillas = false;
        boolean hayParte = false;
        for (int i = 0; i < texto.length(); i++) {
            char c = texto.charAt(i);
            if (c == '\\' && entreComillas && i + 1 < texto.length()) {
                actual.append(texto.charAt(++i));
            } else if (c == '"') {
                entreComillas = !entreComillas;
                hayParte = true;
            } else if (Character.isWhitespace(c) && !entreComillas) {
                if (hayParte) {
                    partes.add(actual.toString());
                    actual.setLength(0);
                    hayParte = false;
                }
            } else {
                actual.append(c);
                hayParte = true;
            }
        }
        if (hayParte) {
            partes.add(actual.toString());
        }
        return partes;
    }
}
