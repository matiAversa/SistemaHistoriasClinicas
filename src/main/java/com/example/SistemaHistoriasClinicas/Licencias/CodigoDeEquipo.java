package com.example.SistemaHistoriasClinicas.Licencias;

import com.example.SistemaHistoriasClinicas.Sistema.EjecutorDeComandos;
import com.example.SistemaHistoriasClinicas.Sistema.SalidasDelSistema;
import com.example.SistemaHistoriasClinicas.Sistema.SistemaOperativo;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Código que identifica a esta computadora, por ejemplo 7F3A-91C2-4D8E-B06A.
 *
 * <p>Se calcula a partir del identificador que el sistema operativo asigna a la
 * instalación (Windows: MachineGuid; macOS: IOPlatformUUID; Linux: machine-id).
 * Cambia solo si se reinstala el sistema operativo. El identificador original no se
 * muestra: se usa un resumen (hash) de él.
 */
@Component
public class CodigoDeEquipo {

    /** Alfabeto sin letras que se confunden (I, L, O, U). Debe coincidir con el generador. */
    static final String ALFABETO = "0123456789ABCDEFGHJKMNPQRSTVWXYZ";

    private static final Pattern UUID_MAC = Pattern.compile("\"IOPlatformUUID\"\\s*=\\s*\"([^\"]+)\"");

    private final EjecutorDeComandos ejecutor;
    private final SistemaOperativo sistema;
    private volatile String calculado;

    @Autowired
    public CodigoDeEquipo(EjecutorDeComandos ejecutor) {
        this(ejecutor, SistemaOperativo.actual());
    }

    CodigoDeEquipo(EjecutorDeComandos ejecutor, SistemaOperativo sistema) {
        this.ejecutor = ejecutor;
        this.sistema = sistema;
    }

    /**
     * @throws IllegalStateException si no se pudo obtener el identificador del sistema
     */
    public String obtener() {
        String codigo = calculado;
        if (codigo == null) {
            String identificador = identificadorDelSistema()
                    .orElseThrow(() -> new IllegalStateException(
                            "No se pudo obtener el identificador de esta computadora."));
            codigo = desdeIdentificador(identificador);
            calculado = codigo;
        }
        return codigo;
    }

    Optional<String> identificadorDelSistema() {
        Optional<String> identificador = switch (sistema) {
            case WINDOWS -> ejecutor.leerSalida(List.of("reg", "query",
                            "HKLM\\SOFTWARE\\Microsoft\\Cryptography", "/v", "MachineGuid", "/reg:64"))
                    .flatMap(SalidasDelSistema::valorDelRegistro);
            case MAC -> ejecutor.leerSalida(List.of("ioreg", "-rd1", "-c", "IOPlatformExpertDevice"))
                    .flatMap(CodigoDeEquipo::uuidDeMac);
            case LINUX -> ejecutor.leerArchivo(Path.of("/etc/machine-id"))
                    .map(String::strip)
                    .filter(id -> !id.isEmpty())
                    .or(() -> ejecutor.leerArchivo(Path.of("/var/lib/dbus/machine-id")));
        };
        return identificador.map(String::strip).filter(id -> !id.isEmpty());
    }

    static Optional<String> uuidDeMac(String salidaIoreg) {
        Matcher m = UUID_MAC.matcher(salidaIoreg);
        return m.find() ? Optional.of(m.group(1)) : Optional.empty();
    }

    /** 80 bits del SHA-256 del identificador, en 16 caracteres agrupados de a 4. */
    static String desdeIdentificador(String identificador) {
        byte[] resumen;
        try {
            resumen = MessageDigest.getInstance("SHA-256").digest(
                    ("historias-clinicas|" + identificador.strip().toLowerCase(Locale.ROOT))
                            .getBytes(StandardCharsets.UTF_8));
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException(e);
        }
        StringBuilder codigo = new StringBuilder();
        int acumulado = 0;
        int bits = 0;
        for (int i = 0; i < 10; i++) {
            acumulado = (acumulado << 8) | (resumen[i] & 0xFF);
            bits += 8;
            while (bits >= 5) {
                bits -= 5;
                codigo.append(ALFABETO.charAt((acumulado >> bits) & 0x1F));
            }
        }
        return codigo.substring(0, 4) + "-" + codigo.substring(4, 8) + "-"
                + codigo.substring(8, 12) + "-" + codigo.substring(12, 16);
    }
}
