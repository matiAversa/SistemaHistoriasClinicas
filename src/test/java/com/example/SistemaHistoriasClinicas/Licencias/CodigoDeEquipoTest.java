package com.example.SistemaHistoriasClinicas.Licencias;

import com.example.SistemaHistoriasClinicas.Sistema.EjecutorDeComandos;
import com.example.SistemaHistoriasClinicas.Sistema.SistemaOperativo;
import org.junit.jupiter.api.Test;

import java.nio.file.Path;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class CodigoDeEquipoTest {

    /** Simula comandos y archivos del sistema operativo. */
    static class SistemaSimulado extends EjecutorDeComandos {
        final Map<List<String>, String> salidas = new HashMap<>();
        final Map<Path, String> archivos = new HashMap<>();
        int consultas;

        @Override
        public Optional<String> leerSalida(List<String> comando) {
            consultas++;
            return Optional.ofNullable(salidas.get(comando));
        }

        @Override
        public Optional<String> leerArchivo(Path archivo) {
            consultas++;
            return Optional.ofNullable(archivos.get(archivo));
        }
    }

    private static final String FORMATO = "[0-9A-HJKMNP-TV-Z]{4}(-[0-9A-HJKMNP-TV-Z]{4}){3}";

    @Test
    void enLinuxUsaElMachineId() {
        SistemaSimulado sistema = new SistemaSimulado();
        sistema.archivos.put(Path.of("/etc/machine-id"), "4c4c4544004a3510804dc4c04f374d33\n");

        String codigo = new CodigoDeEquipo(sistema, SistemaOperativo.LINUX).obtener();

        assertThat(codigo).matches(FORMATO)
                .isEqualTo(CodigoDeEquipo.desdeIdentificador("4c4c4544004a3510804dc4c04f374d33"));
    }

    @Test
    void enLinuxSinMachineIdUsaElDeDbus() {
        SistemaSimulado sistema = new SistemaSimulado();
        sistema.archivos.put(Path.of("/etc/machine-id"), "  \n");
        sistema.archivos.put(Path.of("/var/lib/dbus/machine-id"), "abc123");

        assertThat(new CodigoDeEquipo(sistema, SistemaOperativo.LINUX).obtener())
                .isEqualTo(CodigoDeEquipo.desdeIdentificador("abc123"));
    }

    @Test
    void enWindowsUsaElMachineGuidDelRegistro() {
        SistemaSimulado sistema = new SistemaSimulado();
        sistema.salidas.put(List.of("reg", "query", "HKLM\\SOFTWARE\\Microsoft\\Cryptography", "/v", "MachineGuid",
                "/reg:64"), """

                HKEY_LOCAL_MACHINE\\SOFTWARE\\Microsoft\\Cryptography
                    MachineGuid    REG_SZ    3f2504e0-4f89-11d3-9a0c-0305e82c3301

                """);

        assertThat(new CodigoDeEquipo(sistema, SistemaOperativo.WINDOWS).obtener())
                .isEqualTo(CodigoDeEquipo.desdeIdentificador("3f2504e0-4f89-11d3-9a0c-0305e82c3301"));
    }

    @Test
    void enMacUsaElIOPlatformUUID() {
        SistemaSimulado sistema = new SistemaSimulado();
        sistema.salidas.put(List.of("ioreg", "-rd1", "-c", "IOPlatformExpertDevice"), """
                +-o J314sAP  <class IOPlatformExpertDevice, id 0x100000110, registered>
                    {
                      "IOPlatformSerialNumber" = "C02XXXXXXXXX"
                      "IOPlatformUUID" = "8A1B2C3D-1111-2222-3333-444455556666"
                    }
                """);

        assertThat(new CodigoDeEquipo(sistema, SistemaOperativo.MAC).obtener())
                .isEqualTo(CodigoDeEquipo.desdeIdentificador("8A1B2C3D-1111-2222-3333-444455556666"));
    }

    @Test
    void siNoHayIdentificadorNoInventaUnCodigo() {
        SistemaSimulado sistema = new SistemaSimulado();

        assertThatThrownBy(() -> new CodigoDeEquipo(sistema, SistemaOperativo.LINUX).obtener())
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    void seCalculaUnaSolaVez() {
        SistemaSimulado sistema = new SistemaSimulado();
        sistema.archivos.put(Path.of("/etc/machine-id"), "abc");
        CodigoDeEquipo codigo = new CodigoDeEquipo(sistema, SistemaOperativo.LINUX);

        codigo.obtener();
        codigo.obtener();

        assertThat(sistema.consultas).isEqualTo(1);
    }

    @Test
    void elCodigoEsEstableYDistintoParaCadaIdentificador() {
        assertThat(CodigoDeEquipo.desdeIdentificador("ABC")).isEqualTo(CodigoDeEquipo.desdeIdentificador(" abc\n"));
        assertThat(CodigoDeEquipo.desdeIdentificador("abc")).isNotEqualTo(CodigoDeEquipo.desdeIdentificador("abd"));
        assertThat(CodigoDeEquipo.desdeIdentificador("cualquier cosa")).matches(FORMATO);
    }

    @Test
    void elCodigoNoContieneElIdentificadorOriginal() {
        String identificador = "4c4c4544004a3510804dc4c04f374d33";

        assertThat(CodigoDeEquipo.desdeIdentificador(identificador).replace("-", "").toLowerCase())
                .isNotEqualTo(identificador.substring(0, 16));
    }
}
