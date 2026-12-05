package com.example.SistemaHistoriasClinicas.Licencias;

import com.example.SistemaHistoriasClinicas.Soporte.FirmadorDePrueba;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.security.KeyPair;
import java.security.KeyPairGenerator;
import java.time.LocalDate;
import java.util.Base64;

import static com.example.SistemaHistoriasClinicas.Soporte.FirmadorDePrueba.EQUIPO;
import static com.example.SistemaHistoriasClinicas.Soporte.FirmadorDePrueba.OTRO_EQUIPO;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class VerificadorDeLicenciasTest {

    private VerificadorDeLicencias verificador;

    @BeforeEach
    void cargarClavePublicaDePrueba() throws Exception {
        try (InputStream entrada = getClass().getResourceAsStream("/licencia/clave-publica-test.pem")) {
            String pem = new String(entrada.readAllBytes(), StandardCharsets.US_ASCII);
            verificador = new VerificadorDeLicencias(VerificadorDeLicencias.leerClavePublica(pem));
        }
    }

    @Test
    void aceptaUnCodigoFirmadoParaEsteEquipo() throws LicenciaInvalidaException {
        Licencia licencia = verificador.verificar(FirmadorDePrueba.codigo(EQUIPO, "Consultorio Dr. Pérez"), EQUIPO);

        assertThat(licencia.cliente()).isEqualTo("Consultorio Dr. Pérez");
        assertThat(licencia.codigoDeEquipo()).isEqualTo(EQUIPO);
        assertThat(licencia.emitida()).isEqualTo(LocalDate.of(2026, 12, 5));
    }

    @Test
    void aceptaElCodigoConEspaciosYSaltosDeLineaAlPegar() throws LicenciaInvalidaException {
        String codigo = FirmadorDePrueba.codigo(EQUIPO, "Ana");
        String pegado = "  " + codigo.substring(0, 30) + "\n " + codigo.substring(30, 70) + "\r\n"
                + codigo.substring(70) + "  \n";

        assertThat(verificador.verificar(pegado, EQUIPO).cliente()).isEqualTo("Ana");
    }

    @Test
    void aceptaElContenidoDeUnArchivoLicConComentarios() throws LicenciaInvalidaException {
        String archivo = "# Licencia - Sistema de Historias Clínicas\n# Cliente: Ana\n"
                + FirmadorDePrueba.codigo(EQUIPO, "Ana") + "\n";

        assertThat(verificador.verificar(archivo, EQUIPO).cliente()).isEqualTo("Ana");
    }

    @Test
    void rechazaUnaLicenciaDeOtraComputadora() {
        String codigo = FirmadorDePrueba.codigo(OTRO_EQUIPO, "Ana");

        assertThatThrownBy(() -> verificador.verificar(codigo, EQUIPO))
                .isInstanceOf(LicenciaInvalidaException.class)
                .hasMessageContaining("otra computadora")
                .hasMessageContaining(EQUIPO);
    }

    @Test
    void rechazaUnCodigoConElClienteModificado() {
        String codigo = FirmadorDePrueba.codigo(EQUIPO, "Ana");
        String[] partes = codigo.split("\\.");
        String datosFalsos = new String(Base64.getUrlDecoder().decode(partes[1]), StandardCharsets.UTF_8)
                .replace("cliente=Ana", "cliente=Otro");
        String alterado = partes[0] + "." + Base64.getUrlEncoder().withoutPadding()
                .encodeToString(datosFalsos.getBytes(StandardCharsets.UTF_8)) + "." + partes[2];

        assertThatThrownBy(() -> verificador.verificar(alterado, EQUIPO))
                .isInstanceOf(LicenciaInvalidaException.class)
                .hasMessageContaining("no es válido");
    }

    @Test
    void rechazaUnCodigoFirmadoConOtraClave() throws Exception {
        KeyPair otraClave = KeyPairGenerator.getInstance("Ed25519").generateKeyPair();
        String falso = FirmadorDePrueba.firmar(
                ("formato=1\nequipo=" + EQUIPO + "\ncliente=Pirata\nemitida=2026-12-05\n")
                        .getBytes(StandardCharsets.UTF_8),
                otraClave.getPrivate());

        assertThatThrownBy(() -> verificador.verificar(falso, EQUIPO))
                .isInstanceOf(LicenciaInvalidaException.class);
    }

    @Test
    void rechazaUnCodigoIncompleto() {
        String codigo = FirmadorDePrueba.codigo(EQUIPO, "Ana");

        assertThatThrownBy(() -> verificador.verificar(codigo.substring(0, codigo.length() - 5), EQUIPO))
                .isInstanceOf(LicenciaInvalidaException.class);
    }

    @Test
    void rechazaTextoCualquiera() {
        assertThatThrownBy(() -> verificador.verificar("asd123", EQUIPO))
                .isInstanceOf(LicenciaInvalidaException.class);
        assertThatThrownBy(() -> verificador.verificar("HC1.%%%.%%%", EQUIPO))
                .isInstanceOf(LicenciaInvalidaException.class);
        assertThatThrownBy(() -> verificador.verificar("   ", EQUIPO))
                .isInstanceOf(LicenciaInvalidaException.class)
                .hasMessageContaining("No se ingresó");
        assertThatThrownBy(() -> verificador.verificar(null, EQUIPO))
                .isInstanceOf(LicenciaInvalidaException.class);
    }

    @Test
    void rechazaOtroFormatoAunqueEsteFirmado() {
        String codigo = FirmadorDePrueba.codigoConDatos(
                "formato=2\nequipo=" + EQUIPO + "\ncliente=Ana\nemitida=2026-12-05\n");

        assertThatThrownBy(() -> verificador.verificar(codigo, EQUIPO))
                .isInstanceOf(LicenciaInvalidaException.class)
                .hasMessageContaining("versión distinta");
    }

    @Test
    void rechazaDatosFirmadosPeroIncompletos() {
        String sinCliente = FirmadorDePrueba.codigoConDatos("formato=1\nequipo=" + EQUIPO + "\nemitida=2026-12-05\n");
        String sinFecha = FirmadorDePrueba.codigoConDatos("formato=1\nequipo=" + EQUIPO + "\ncliente=Ana\n");

        assertThatThrownBy(() -> verificador.verificar(sinCliente, EQUIPO)).isInstanceOf(LicenciaInvalidaException.class);
        assertThatThrownBy(() -> verificador.verificar(sinFecha, EQUIPO)).isInstanceOf(LicenciaInvalidaException.class);
    }
}
