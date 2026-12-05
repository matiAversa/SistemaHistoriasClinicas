package com.example.SistemaHistoriasClinicas.Licencias;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.Resource;
import org.springframework.stereotype.Service;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.security.GeneralSecurityException;

/**
 * Activación de la app en esta computadora. La licencia se guarda en un archivo
 * (por defecto DataBaseSQLite/licencia.lic); no hace falta esconderlo: está firmada
 * y atada al código de equipo, así que copiada a otra computadora no sirve.
 */
@Service
public class LicenciaService {

    private static final Logger log = LoggerFactory.getLogger(LicenciaService.class);

    /** Resultado de revisar la licencia guardada al iniciar. */
    public record Estado(Licencia licencia, String motivo) {
        public boolean activa() {
            return licencia != null;
        }
    }

    private final CodigoDeEquipo codigoDeEquipo;
    private final Resource recursoClavePublica;
    private final Path archivoLicencia;
    private volatile VerificadorDeLicencias verificador;

    public LicenciaService(
            CodigoDeEquipo codigoDeEquipo,
            @Value("${app.licencia.clave-publica:classpath:licencia/clave-publica.pem}") Resource recursoClavePublica,
            @Value("${app.licencia.archivo:./DataBaseSQLite/licencia.lic}") String archivoLicencia) {
        this.codigoDeEquipo = codigoDeEquipo;
        this.recursoClavePublica = recursoClavePublica;
        this.archivoLicencia = Path.of(archivoLicencia).toAbsolutePath().normalize();
    }

    public String codigoDeEquipo() {
        return codigoDeEquipo.obtener();
    }

    /**
     * Revisa la licencia guardada. Nunca lanza por una licencia mala: devuelve el
     * motivo para mostrarlo en la pantalla de activación.
     *
     * @throws IllegalStateException si la app no tiene clave pública o no se puede
     *                               identificar la computadora (no se puede activar)
     */
    public Estado revisarLicenciaGuardada() {
        VerificadorDeLicencias verificadorActual = verificador();
        String equipo = codigoDeEquipo();
        if (!Files.exists(archivoLicencia)) {
            return new Estado(null, null);
        }
        try {
            String contenido = Files.readString(archivoLicencia, StandardCharsets.UTF_8);
            return new Estado(verificadorActual.verificar(contenido, equipo), null);
        } catch (LicenciaInvalidaException e) {
            log.warn("La licencia guardada no es válida para este equipo: {}", e.getMessage());
            return new Estado(null, "La licencia guardada no es válida para esta computadora. "
                    + "Hace falta un código de activación nuevo.");
        } catch (IOException e) {
            log.error("No se pudo leer la licencia {}", archivoLicencia, e);
            return new Estado(null, "No se pudo leer la licencia guardada.");
        }
    }

    /** Verifica el código (o el contenido de un .lic) y, si es válido, lo guarda. */
    public Licencia activar(String codigoOArchivo) throws LicenciaInvalidaException {
        Licencia licencia = verificador().verificar(codigoOArchivo, codigoDeEquipo());
        String codigo = VerificadorDeLicencias.extraerCodigo(codigoOArchivo);
        String contenido = "# Licencia - Sistema de Historias Clínicas\n"
                + "# Cliente: " + licencia.cliente() + "\n"
                + "# Código de equipo: " + licencia.codigoDeEquipo() + "\n"
                + "# Emitida: " + licencia.emitida() + "\n"
                + codigo + "\n";
        try {
            Files.createDirectories(archivoLicencia.getParent());
            Path temporal = archivoLicencia.resolveSibling(archivoLicencia.getFileName() + ".tmp");
            Files.writeString(temporal, contenido, StandardCharsets.UTF_8);
            Files.move(temporal, archivoLicencia, StandardCopyOption.REPLACE_EXISTING);
        } catch (IOException e) {
            log.error("No se pudo guardar la licencia en {}", archivoLicencia, e);
            throw new LicenciaInvalidaException(
                    "El código es válido, pero no se pudo guardar la licencia en " + archivoLicencia + ".");
        }
        return licencia;
    }

    public Path getArchivoLicencia() {
        return archivoLicencia;
    }

    private VerificadorDeLicencias verificador() {
        VerificadorDeLicencias actual = verificador;
        if (actual == null) {
            if (!recursoClavePublica.exists()) {
                throw new IllegalStateException("Esta copia de la aplicación no tiene configurada la clave "
                        + "pública de licencias (licencia/clave-publica.pem). Ejecutá el generador de "
                        + "licencias y volvé a compilar.");
            }
            try {
                String pem = recursoClavePublica.getContentAsString(StandardCharsets.US_ASCII);
                actual = new VerificadorDeLicencias(VerificadorDeLicencias.leerClavePublica(pem));
            } catch (IOException | GeneralSecurityException e) {
                throw new IllegalStateException("La clave pública de licencias no es válida.", e);
            }
            verificador = actual;
        }
        return actual;
    }
}
