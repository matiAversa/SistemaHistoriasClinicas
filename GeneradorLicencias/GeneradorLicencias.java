import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.PrintStream;
import java.nio.charset.Charset;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.security.GeneralSecurityException;
import java.security.KeyFactory;
import java.security.KeyPair;
import java.security.KeyPairGenerator;
import java.security.PrivateKey;
import java.security.PublicKey;
import java.security.Signature;
import java.security.spec.PKCS8EncodedKeySpec;
import java.security.spec.X509EncodedKeySpec;
import java.text.Normalizer;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Base64;
import java.util.Locale;

/**
 * Generador de licencias del Sistema de Historias Clínicas.
 *
 * <p>Uso (desde esta carpeta): {@code java GeneradorLicencias.java}, o los scripts
 * generar.sh / generar.bat. Es interactivo: pide el código de equipo que muestra la
 * app en la computadora del comprador y el nombre del cliente, y genera el código de
 * activación y un archivo .lic.
 *
 * <p>La primera vez crea el par de claves en ./claves. La clave privada NO se debe
 * compartir ni subir a git (la carpeta está en .gitignore); hay que respaldarla.
 *
 * <p>FORMATO (debe coincidir con com.example.SistemaHistoriasClinicas.Licencias.FormatoLicencia):
 * <pre>
 *   datos  = "formato=1\nequipo=XXXX-XXXX-XXXX-XXXX\ncliente=...\nemitida=AAAA-MM-DD\n" (UTF-8)
 *   firma  = Ed25519(datos)
 *   código = "HC1." + base64url(datos) + "." + base64url(firma)   (sin relleno "=")
 * </pre>
 */
public class GeneradorLicencias {

    static final String PREFIJO = "HC1";
    static final String ALFABETO_EQUIPO = "0123456789ABCDEFGHJKMNPQRSTVWXYZ";
    static final int LARGO_MAXIMO_CLIENTE = 120;

    private final Path carpetaClaves;
    private final Path carpetaLicencias;
    private final Path clavePublicaDeLaApp;
    private final BufferedReader entrada;
    private final PrintStream salida;

    GeneradorLicencias(Path carpetaGenerador, BufferedReader entrada, PrintStream salida) {
        Path base = carpetaGenerador.toAbsolutePath().normalize();
        this.carpetaClaves = base.resolve("claves");
        this.carpetaLicencias = base.resolve("licencias-emitidas");
        this.clavePublicaDeLaApp = base.getParent() == null ? null
                : base.getParent().resolve("src/main/resources/licencia/clave-publica.pem");
        this.entrada = entrada;
        this.salida = salida;
    }

    public static void main(String[] args) throws Exception {
        Charset charset = System.console() != null ? System.console().charset() : Charset.defaultCharset();
        PrintStream salida = new PrintStream(System.out, true, charset);
        BufferedReader entrada = new BufferedReader(new InputStreamReader(System.in, charset));
        Path carpeta = Path.of(System.getProperty("generador.carpeta", "."));
        try {
            new GeneradorLicencias(carpeta, entrada, salida).ejecutar();
        } catch (IOException | GeneralSecurityException e) {
            salida.println();
            salida.println("ERROR: " + e.getMessage());
            System.exit(1);
        }
    }

    void ejecutar() throws IOException, GeneralSecurityException {
        salida.println("==============================================================");
        salida.println("  Generador de licencias - Sistema de Historias Clínicas");
        salida.println("==============================================================");

        KeyPair claves = cargarOCrearClaves();

        while (true) {
            salida.println();
            String equipo = pedirCodigoDeEquipo();
            if (equipo == null) {
                return;
            }
            String cliente = pedirCliente();
            if (cliente == null) {
                return;
            }

            salida.println();
            salida.println("  Código de equipo: " + equipo);
            salida.println("  Cliente:          " + cliente);
            String confirmacion = preguntar("¿Generar la licencia? (s/n): ");
            if (confirmacion == null) {
                return;
            }
            if (confirmacion.trim().equalsIgnoreCase("s")) {
                generar(claves.getPrivate(), equipo, cliente, LocalDate.now());
            } else {
                salida.println("No se generó la licencia.");
            }

            String otra = preguntar("¿Generar otra licencia? (s/n): ");
            if (otra == null || !otra.trim().equalsIgnoreCase("s")) {
                salida.println("Listo.");
                return;
            }
        }
    }

    // ------------------------------------------------------------------ claves

    private KeyPair cargarOCrearClaves() throws IOException, GeneralSecurityException {
        Path privada = carpetaClaves.resolve("clave-privada.pem");
        Path publica = carpetaClaves.resolve("clave-publica.pem");

        if (Files.exists(privada) && Files.exists(publica)) {
            KeyFactory fabrica = KeyFactory.getInstance("Ed25519");
            PrivateKey clavePrivada = fabrica.generatePrivate(new PKCS8EncodedKeySpec(leerPem(privada)));
            PublicKey clavePublica = fabrica.generatePublic(new X509EncodedKeySpec(leerPem(publica)));
            salida.println("Claves cargadas desde " + carpetaClaves);
            avisarSiLaAppTieneOtraClave(publica);
            return new KeyPair(clavePublica, clavePrivada);
        }
        if (Files.exists(privada) || Files.exists(publica)) {
            throw new IOException("Falta una de las claves en " + carpetaClaves
                    + ". No se crean claves nuevas para no invalidar las licencias ya emitidas.");
        }

        salida.println();
        salida.println("No hay claves: se crea un par de claves nuevo (solo pasa la primera vez).");
        KeyPair claves = KeyPairGenerator.getInstance("Ed25519").generateKeyPair();
        Files.createDirectories(carpetaClaves);
        escribirPem(privada, "PRIVATE KEY", claves.getPrivate().getEncoded());
        escribirPem(publica, "PUBLIC KEY", claves.getPublic().getEncoded());
        salida.println("  Clave privada: " + privada);
        salida.println("  Clave pública: " + publica);
        salida.println();
        salida.println("  IMPORTANTE: hacé una copia de respaldo de la carpeta 'claves' fuera de esta");
        salida.println("  computadora. Si la perdés, no vas a poder activar más instalaciones de esta");
        salida.println("  versión de la app. No la compartas con nadie.");

        if (clavePublicaDeLaApp != null && Files.isDirectory(clavePublicaDeLaApp.getParent().getParent())) {
            Files.createDirectories(clavePublicaDeLaApp.getParent());
            Files.copy(publica, clavePublicaDeLaApp, java.nio.file.StandardCopyOption.REPLACE_EXISTING);
            salida.println();
            salida.println("  Se copió la clave pública a la app: " + clavePublicaDeLaApp);
            salida.println("  Hay que volver a compilar la app para que la incluya.");
        } else {
            salida.println();
            salida.println("  Copiá la clave pública a src/main/resources/licencia/clave-publica.pem de la app.");
        }
        return claves;
    }

    private void avisarSiLaAppTieneOtraClave(Path publica) throws IOException {
        if (clavePublicaDeLaApp != null && Files.exists(clavePublicaDeLaApp)
                && !Files.readString(clavePublicaDeLaApp).strip().equals(Files.readString(publica).strip())) {
            salida.println();
            salida.println("ATENCIÓN: la clave pública de la app (" + clavePublicaDeLaApp + ")");
            salida.println("no coincide con la de este generador. Las licencias no van a funcionar.");
        }
    }

    private static byte[] leerPem(Path archivo) throws IOException {
        StringBuilder base64 = new StringBuilder();
        for (String linea : Files.readAllLines(archivo, StandardCharsets.US_ASCII)) {
            if (!linea.startsWith("-----")) {
                base64.append(linea.strip());
            }
        }
        return Base64.getDecoder().decode(base64.toString());
    }

    private static void escribirPem(Path archivo, String tipo, byte[] contenido) throws IOException {
        String texto = "-----BEGIN " + tipo + "-----\n"
                + Base64.getMimeEncoder(64, "\n".getBytes(StandardCharsets.US_ASCII)).encodeToString(contenido)
                + "\n-----END " + tipo + "-----\n";
        Files.writeString(archivo, texto, StandardCharsets.US_ASCII);
    }

    // ------------------------------------------------------------- preguntas

    private String preguntar(String pregunta) throws IOException {
        salida.print(pregunta);
        salida.flush();
        return entrada.readLine();
    }

    private String pedirCodigoDeEquipo() throws IOException {
        while (true) {
            String texto = preguntar("Código de equipo (lo muestra la app del comprador): ");
            if (texto == null) {
                return null;
            }
            String normalizado = normalizarCodigoDeEquipo(texto);
            if (normalizado != null) {
                return normalizado;
            }
            salida.println("  Código inválido: deben ser 16 caracteres, por ejemplo 7F3A-91C2-4D8E-B06A.");
        }
    }

    private String pedirCliente() throws IOException {
        while (true) {
            String texto = preguntar("Nombre del cliente: ");
            if (texto == null) {
                return null;
            }
            String cliente = texto.strip();
            if (cliente.isEmpty()) {
                salida.println("  El nombre no puede estar vacío.");
            } else if (cliente.length() > LARGO_MAXIMO_CLIENTE) {
                salida.println("  El nombre es demasiado largo (máximo " + LARGO_MAXIMO_CLIENTE + " caracteres).");
            } else {
                return cliente;
            }
        }
    }

    /** Acepta minúsculas, espacios, con o sin guiones, y confusiones O/0 e I/L/1. */
    static String normalizarCodigoDeEquipo(String texto) {
        StringBuilder limpio = new StringBuilder();
        for (char c : texto.toUpperCase(Locale.ROOT).toCharArray()) {
            if (c == '-' || Character.isWhitespace(c)) {
                continue;
            }
            if (c == 'O') {
                c = '0';
            } else if (c == 'I' || c == 'L') {
                c = '1';
            }
            if (ALFABETO_EQUIPO.indexOf(c) < 0) {
                return null;
            }
            limpio.append(c);
        }
        if (limpio.length() != 16) {
            return null;
        }
        return limpio.substring(0, 4) + "-" + limpio.substring(4, 8) + "-"
                + limpio.substring(8, 12) + "-" + limpio.substring(12, 16);
    }

    // --------------------------------------------------------------- licencia

    private void generar(PrivateKey clavePrivada, String equipo, String cliente, LocalDate emitida)
            throws IOException, GeneralSecurityException {
        String codigo = codigoDeActivacion(clavePrivada, equipo, cliente, emitida);

        Files.createDirectories(carpetaLicencias);
        Path archivo = carpetaLicencias.resolve(emitida + "_" + nombreDeArchivo(cliente) + "_"
                + equipo.substring(0, 4) + ".lic");
        Files.writeString(archivo, contenidoDelArchivo(codigo, equipo, cliente, emitida), StandardCharsets.UTF_8);
        registrar(equipo, cliente, emitida, archivo);

        salida.println();
        salida.println("---------------------- CÓDIGO DE ACTIVACIÓN ----------------------");
        salida.println(codigo);
        salida.println("------------------------------------------------------------------");
        salida.println("Archivo .lic: " + archivo);
        salida.println("Registrado en: " + carpetaClaves.resolve("registro-licencias.csv"));
    }

    static String codigoDeActivacion(PrivateKey clavePrivada, String equipo, String cliente, LocalDate emitida)
            throws GeneralSecurityException {
        byte[] datos = ("formato=1\n"
                + "equipo=" + equipo + "\n"
                + "cliente=" + cliente.replaceAll("[\\r\\n]", " ") + "\n"
                + "emitida=" + emitida + "\n").getBytes(StandardCharsets.UTF_8);
        Signature firmador = Signature.getInstance("Ed25519");
        firmador.initSign(clavePrivada);
        firmador.update(datos);
        Base64.Encoder base64 = Base64.getUrlEncoder().withoutPadding();
        return PREFIJO + "." + base64.encodeToString(datos) + "." + base64.encodeToString(firmador.sign());
    }

    private static String contenidoDelArchivo(String codigo, String equipo, String cliente, LocalDate emitida) {
        return "# Licencia - Sistema de Historias Clínicas\n"
                + "# Cliente: " + cliente + "\n"
                + "# Código de equipo: " + equipo + "\n"
                + "# Emitida: " + emitida + "\n"
                + codigo + "\n";
    }

    private void registrar(String equipo, String cliente, LocalDate emitida, Path archivo) throws IOException {
        Path registro = carpetaClaves.resolve("registro-licencias.csv");
        if (!Files.exists(registro)) {
            // BOM para que Excel muestre bien los acentos; ";" es el separador de Excel en español.
            Files.writeString(registro, "﻿fecha_hora;cliente;codigo_equipo;emitida;archivo\n",
                    StandardCharsets.UTF_8);
        }
        String linea = String.join(";",
                LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss")),
                csv(cliente), equipo, emitida.toString(), csv(archivo.getFileName().toString())) + "\n";
        Files.writeString(registro, linea, StandardCharsets.UTF_8, StandardOpenOption.APPEND);
    }

    private static String csv(String valor) {
        if (valor.contains(";") || valor.contains("\"")) {
            return "\"" + valor.replace("\"", "\"\"") + "\"";
        }
        return valor;
    }

    private static String nombreDeArchivo(String cliente) {
        String sinAcentos = Normalizer.normalize(cliente, Normalizer.Form.NFD).replaceAll("\\p{M}", "");
        String limpio = sinAcentos.replaceAll("[^A-Za-z0-9]+", "-").replaceAll("(^-|-$)", "");
        if (limpio.length() > 40) {
            limpio = limpio.substring(0, 40);
        }
        return limpio.isEmpty() ? "cliente" : limpio;
    }
}
