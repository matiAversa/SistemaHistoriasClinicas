package com.example.SistemaHistoriasClinicas.Soporte;

import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.KeyFactory;
import java.security.PrivateKey;
import java.security.Signature;
import java.security.spec.PKCS8EncodedKeySpec;
import java.time.LocalDate;
import java.util.Base64;

/**
 * Genera códigos de activación con la clave privada de PRUEBA
 * (src/test/resources/licencia), con el mismo formato que GeneradorLicencias.
 * La compatibilidad con el generador real la verifica GeneradorLicenciasTest.
 */
public final class FirmadorDePrueba {

    public static final String EQUIPO = "AAAA-BBBB-CCCC-DDDD";
    public static final String OTRO_EQUIPO = "ZZZZ-YYYY-XXXX-WWWW";

    private static final PrivateKey CLAVE = cargarClave();

    private FirmadorDePrueba() {
    }

    public static String codigo(String equipo, String cliente) {
        return codigoConDatos("formato=1\nequipo=" + equipo + "\ncliente=" + cliente
                + "\nemitida=" + LocalDate.of(2026, 12, 5) + "\n");
    }

    /** Firma datos arbitrarios (para probar formatos raros o campos faltantes). */
    public static String codigoConDatos(String datos) {
        return firmar(datos.getBytes(StandardCharsets.UTF_8), CLAVE);
    }

    public static String firmar(byte[] datos, PrivateKey clave) {
        try {
            Signature firmador = Signature.getInstance("Ed25519");
            firmador.initSign(clave);
            firmador.update(datos);
            Base64.Encoder base64 = Base64.getUrlEncoder().withoutPadding();
            return "HC1." + base64.encodeToString(datos) + "." + base64.encodeToString(firmador.sign());
        } catch (GeneralSecurityException e) {
            throw new IllegalStateException(e);
        }
    }

    private static PrivateKey cargarClave() {
        try (InputStream entrada = FirmadorDePrueba.class.getResourceAsStream("/licencia/clave-privada-test.pem")) {
            String pem = new String(entrada.readAllBytes(), StandardCharsets.US_ASCII);
            String base64 = pem.replaceAll("-----[^-]+-----", "").replaceAll("\\s", "");
            return KeyFactory.getInstance("Ed25519")
                    .generatePrivate(new PKCS8EncodedKeySpec(Base64.getDecoder().decode(base64)));
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        } catch (GeneralSecurityException e) {
            throw new IllegalStateException(e);
        }
    }
}
