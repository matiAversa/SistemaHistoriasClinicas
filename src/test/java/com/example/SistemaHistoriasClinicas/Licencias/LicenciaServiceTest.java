package com.example.SistemaHistoriasClinicas.Licencias;

import com.example.SistemaHistoriasClinicas.Soporte.FirmadorDePrueba;
import com.example.SistemaHistoriasClinicas.Soporte.PruebaConBaseDeDatos;
import org.junit.jupiter.api.Test;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.core.io.FileSystemResource;

import java.nio.file.Files;
import java.nio.file.Path;

import static com.example.SistemaHistoriasClinicas.Soporte.FirmadorDePrueba.EQUIPO;
import static com.example.SistemaHistoriasClinicas.Soporte.FirmadorDePrueba.OTRO_EQUIPO;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.when;

class LicenciaServiceTest extends PruebaConBaseDeDatos {

    @Test
    void sinArchivoNoHayLicenciaNiMotivo() {
        LicenciaService.Estado estado = licenciaService.revisarLicenciaGuardada();

        assertThat(estado.activa()).isFalse();
        assertThat(estado.motivo()).isNull();
    }

    @Test
    void activarGuardaLaLicenciaYAlReiniciarSigueActiva() throws Exception {
        Licencia licencia = licenciaService.activar(FirmadorDePrueba.codigo(EQUIPO, "Dr. Pérez"));

        assertThat(licencia.cliente()).isEqualTo("Dr. Pérez");
        assertThat(licenciaService.getArchivoLicencia()).exists();
        assertThat(Files.readString(licenciaService.getArchivoLicencia())).contains("# Cliente: Dr. Pérez");

        LicenciaService.Estado estado = licenciaService.revisarLicenciaGuardada();
        assertThat(estado.activa()).isTrue();
        assertThat(estado.licencia().cliente()).isEqualTo("Dr. Pérez");
    }

    @Test
    void unCodigoInvalidoNoGuardaNada() {
        assertThatThrownBy(() -> licenciaService.activar("asd123"))
                .isInstanceOf(LicenciaInvalidaException.class);
        assertThatThrownBy(() -> licenciaService.activar(FirmadorDePrueba.codigo(OTRO_EQUIPO, "Ana")))
                .isInstanceOf(LicenciaInvalidaException.class);

        assertThat(licenciaService.getArchivoLicencia()).doesNotExist();
    }

    @Test
    void laLicenciaCopiadaAOtraComputadoraNoSirve() throws Exception {
        licenciaService.activar(FirmadorDePrueba.codigo(EQUIPO, "Dr. Pérez"));

        // Misma carpeta con la licencia, pero la app corre en otra computadora.
        when(codigoDeEquipo.obtener()).thenReturn(OTRO_EQUIPO);

        LicenciaService.Estado estado = licenciaService.revisarLicenciaGuardada();
        assertThat(estado.activa()).isFalse();
        assertThat(estado.motivo()).contains("no es válida para esta computadora");
    }

    @Test
    void unArchivoDeLicenciaEditadoAManoNoSirve() throws Exception {
        licenciaService.activar(FirmadorDePrueba.codigo(EQUIPO, "Dr. Pérez"));
        Path archivo = licenciaService.getArchivoLicencia();
        Files.writeString(archivo, Files.readString(archivo).replace("HC1.", "HC1.x"));

        assertThat(licenciaService.revisarLicenciaGuardada().activa()).isFalse();
    }

    @Test
    void activarConUnaLicenciaNuevaReemplazaLaAnterior() throws Exception {
        licenciaService.activar(FirmadorDePrueba.codigo(EQUIPO, "Viejo"));

        licenciaService.activar(FirmadorDePrueba.codigo(EQUIPO, "Nuevo"));

        assertThat(licenciaService.revisarLicenciaGuardada().licencia().cliente()).isEqualTo("Nuevo");
    }

    @Test
    void sinClavePublicaNoSePuedeVerificar() {
        LicenciaService sinClave = new LicenciaService(codigoDeEquipo,
                new FileSystemResource("no-existe/clave-publica.pem"), "target/otra-licencia.lic");

        assertThatThrownBy(sinClave::revisarLicenciaGuardada)
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("clave pública");
    }

    @Test
    void conUnaClavePublicaRotaNoSePuedeVerificar() {
        LicenciaService claveRota = new LicenciaService(codigoDeEquipo,
                new ByteArrayResource("no es una clave".getBytes()), "target/otra-licencia.lic");

        assertThatThrownBy(claveRota::revisarLicenciaGuardada)
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    void siNoSePuedeIdentificarLaComputadoraNoSeActiva() {
        when(codigoDeEquipo.obtener()).thenThrow(new IllegalStateException("sin identificador"));

        assertThatThrownBy(() -> licenciaService.activar(FirmadorDePrueba.codigo(EQUIPO, "Ana")))
                .isInstanceOf(IllegalStateException.class);
        assertThat(licenciaService.getArchivoLicencia()).doesNotExist();
    }
}
