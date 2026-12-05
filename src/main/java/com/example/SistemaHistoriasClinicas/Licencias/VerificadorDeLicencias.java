package com.example.SistemaHistoriasClinicas.Licencias;

import java.nio.charset.CharacterCodingException;
import java.nio.charset.CodingErrorAction;
import java.nio.charset.StandardCharsets;
import java.nio.ByteBuffer;
import java.security.GeneralSecurityException;
import java.security.KeyFactory;
import java.security.PublicKey;
import java.security.Signature;
import java.security.spec.X509EncodedKeySpec;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.Base64;
import java.util.HashMap;
import java.util.Map;

/**
 * Verifica códigos de activación generados por GeneradorLicencias.
 *
 * <p>FORMATO (debe coincidir con GeneradorLicencias/GeneradorLicencias.java):
 * <pre>
 *   datos  = "formato=1\nequipo=XXXX-XXXX-XXXX-XXXX\ncliente=...\nemitida=AAAA-MM-DD\n" (UTF-8)
 *   firma  = Ed25519(datos)
 *   código = "HC1." + base64url(datos) + "." + base64url(firma)   (sin relleno "=")
 * </pre>
 * Un archivo .lic contiene el mismo código; las líneas que empiezan con "#" se ignoran.
 */
public class VerificadorDeLicencias {

    private static final String PREFIJO = "HC1";

    private final PublicKey clavePublica;

    public VerificadorDeLicencias(PublicKey clavePublica) {
        this.clavePublica = clavePublica;
    }

    /** Lee una clave pública en formato PEM ("-----BEGIN PUBLIC KEY-----"). */
    public static PublicKey leerClavePublica(String pem) throws GeneralSecurityException {
        StringBuilder base64 = new StringBuilder();
        for (String linea : pem.split("\\R")) {
            if (!linea.startsWith("-----")) {
                base64.append(linea.strip());
            }
        }
        try {
            return KeyFactory.getInstance("Ed25519")
                    .generatePublic(new X509EncodedKeySpec(Base64.getDecoder().decode(base64.toString())));
        } catch (IllegalArgumentException e) {
            throw new GeneralSecurityException("La clave pública no es válida", e);
        }
    }

    /**
     * Comprueba que el texto (código pegado o contenido de un .lic) sea una licencia
     * firmada por el vendedor para el equipo indicado.
     */
    public Licencia verificar(String texto, String codigoDeEquipoActual) throws LicenciaInvalidaException {
        String codigo = extraerCodigo(texto);
        if (codigo.isEmpty()) {
            throw new LicenciaInvalidaException("No se ingresó ningún código de activación.");
        }

        String[] partes = codigo.split("\\.");
        if (partes.length != 3 || !partes[0].equals(PREFIJO)) {
            throw invalido();
        }

        byte[] datos;
        byte[] firma;
        try {
            Base64.Decoder decodificador = Base64.getUrlDecoder();
            datos = decodificador.decode(partes[1]);
            firma = decodificador.decode(partes[2]);
        } catch (IllegalArgumentException e) {
            throw invalido();
        }

        if (!firmaValida(datos, firma)) {
            throw invalido();
        }

        Map<String, String> campos = leerCampos(datos);
        if (!"1".equals(campos.get("formato"))) {
            throw new LicenciaInvalidaException(
                    "El código de activación es de una versión distinta del sistema. Pedí uno nuevo.");
        }
        String equipo = campos.get("equipo");
        String cliente = campos.get("cliente");
        LocalDate emitida;
        try {
            emitida = LocalDate.parse(campos.getOrDefault("emitida", ""));
        } catch (DateTimeParseException e) {
            throw invalido();
        }
        if (equipo == null || cliente == null || cliente.isBlank()) {
            throw invalido();
        }
        if (!equipo.equals(codigoDeEquipoActual)) {
            throw new LicenciaInvalidaException(
                    "El código de activación corresponde a otra computadora (equipo " + equipo
                            + "). El código de esta computadora es " + codigoDeEquipoActual + ".");
        }
        return new Licencia(equipo, cliente, emitida);
    }

    /** Quita comentarios (#) y espacios o saltos de línea que se cuelan al copiar y pegar. */
    static String extraerCodigo(String texto) {
        if (texto == null) {
            return "";
        }
        StringBuilder codigo = new StringBuilder();
        for (String linea : texto.split("\\R")) {
            String limpia = linea.strip();
            if (!limpia.startsWith("#")) {
                codigo.append(limpia.replaceAll("\\s+", ""));
            }
        }
        return codigo.toString();
    }

    private boolean firmaValida(byte[] datos, byte[] firma) {
        try {
            Signature verificador = Signature.getInstance("Ed25519");
            verificador.initVerify(clavePublica);
            verificador.update(datos);
            return verificador.verify(firma);
        } catch (GeneralSecurityException | IllegalArgumentException e) {
            return false;
        }
    }

    private static Map<String, String> leerCampos(byte[] datos) throws LicenciaInvalidaException {
        String texto;
        try {
            texto = StandardCharsets.UTF_8.newDecoder()
                    .onMalformedInput(CodingErrorAction.REPORT)
                    .decode(ByteBuffer.wrap(datos))
                    .toString();
        } catch (CharacterCodingException e) {
            throw invalido();
        }
        Map<String, String> campos = new HashMap<>();
        for (String linea : texto.split("\n")) {
            int igual = linea.indexOf('=');
            if (igual > 0) {
                campos.put(linea.substring(0, igual), linea.substring(igual + 1));
            }
        }
        return campos;
    }

    private static LicenciaInvalidaException invalido() {
        return new LicenciaInvalidaException(
                "El código de activación no es válido. Revisá que esté completo y sin cambios.");
    }
}
