package com.example.SistemaHistoriasClinicas.Licencias;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.concurrent.TimeUnit;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Ejecuta el generador real (GeneradorLicencias/GeneradorLicencias.java) como lo
 * haría el vendedor, en una carpeta temporal, y verifica que la app acepte lo que
 * genera. Garantiza que el generador y la app usen el mismo formato.
 */
class GeneradorLicenciasTest {

    private static final Path FUENTE = Path.of("GeneradorLicencias", "GeneradorLicencias.java").toAbsolutePath();
    private static final String EQUIPO = "7F3A-91C2-4D8E-B06A";

    @TempDir
    Path proyecto;

    private record Resultado(int codigoSalida, String salida) {
    }

    private Path carpetaGenerador() {
        return proyecto.resolve("GeneradorLicencias");
    }

    private Resultado ejecutar(String entrada) throws Exception {
        Files.createDirectories(carpetaGenerador());
        String java = ProcessHandle.current().info().command().orElse("java");
        Process proceso = new ProcessBuilder(java, "-Dfile.encoding=UTF-8", "-Dstdout.encoding=UTF-8",
                "-Dgenerador.carpeta=" + carpetaGenerador(), FUENTE.toString())
                .redirectErrorStream(true)
                .start();
        proceso.getOutputStream().write(entrada.getBytes(StandardCharsets.UTF_8));
        proceso.getOutputStream().close();
        String salida = new String(proceso.getInputStream().readAllBytes(), StandardCharsets.UTF_8);
        assertThat(proceso.waitFor(60, TimeUnit.SECONDS)).isTrue();
        return new Resultado(proceso.exitValue(), salida);
    }

    private static String codigoImpreso(String salida) {
        Matcher m = Pattern.compile("CÓDIGO DE ACTIVACIÓN -+\\R(\\S+)\\R").matcher(salida);
        assertThat(m.find()).as("La salida debe mostrar el código:\n" + salida).isTrue();
        return m.group(1);
    }

    private VerificadorDeLicencias verificadorDelGenerador() throws Exception {
        String pem = Files.readString(carpetaGenerador().resolve("claves/clave-publica.pem"));
        return new VerificadorDeLicencias(VerificadorDeLicencias.leerClavePublica(pem));
    }

    @Test
    void laPrimeraVezCreaLasClavesYLaAppAceptaElCodigoGenerado() throws Exception {
        Files.createDirectories(proyecto.resolve("src/main/resources"));

        Resultado resultado = ejecutar(EQUIPO + "\nConsultorio Dr. Pérez\ns\nn\n");

        assertThat(resultado.codigoSalida()).isZero();
        assertThat(resultado.salida()).contains("se crea un par de claves nuevo", "IMPORTANTE");
        assertThat(carpetaGenerador().resolve("claves/clave-privada.pem")).exists();
        Path clavePublicaApp = proyecto.resolve("src/main/resources/licencia/clave-publica.pem");
        assertThat(clavePublicaApp).hasSameTextualContentAs(carpetaGenerador().resolve("claves/clave-publica.pem"));

        Licencia licencia = verificadorDelGenerador().verificar(codigoImpreso(resultado.salida()), EQUIPO);
        assertThat(licencia.cliente()).isEqualTo("Consultorio Dr. Pérez");
    }

    @Test
    void elArchivoLicSeAceptaYQuedaRegistradoEnElCsv() throws Exception {
        Resultado resultado = ejecutar("7f3a 91c2 4d8e b06a\nClínica Ñandú; Sur\ns\nn\n");

        Path carpetaLicencias = carpetaGenerador().resolve("licencias-emitidas");
        List<Path> archivos;
        try (Stream<Path> lista = Files.list(carpetaLicencias)) {
            archivos = lista.toList();
        }
        assertThat(archivos).hasSize(1);
        assertThat(archivos.get(0).getFileName().toString()).endsWith("_Clinica-Nandu-Sur_7F3A.lic");

        String contenido = Files.readString(archivos.get(0));
        Licencia licencia = verificadorDelGenerador().verificar(contenido, EQUIPO);
        assertThat(licencia.cliente()).isEqualTo("Clínica Ñandú; Sur");
        assertThat(contenido).contains(codigoImpreso(resultado.salida()));

        List<String> registro = Files.readAllLines(carpetaGenerador().resolve("claves/registro-licencias.csv"));
        assertThat(registro).hasSize(2);
        assertThat(registro.get(1)).contains("\"Clínica Ñandú; Sur\"", EQUIPO);
    }

    @Test
    void reutilizaLasClavesEnLasSiguientesEjecuciones() throws Exception {
        ejecutar(EQUIPO + "\nPrimero\ns\nn\n");
        String clavePrivada = Files.readString(carpetaGenerador().resolve("claves/clave-privada.pem"));

        Resultado segunda = ejecutar(EQUIPO + "\nSegundo\ns\nn\n");

        assertThat(segunda.salida()).contains("Claves cargadas").doesNotContain("par de claves nuevo");
        assertThat(Files.readString(carpetaGenerador().resolve("claves/clave-privada.pem"))).isEqualTo(clavePrivada);
        assertThat(verificadorDelGenerador().verificar(codigoImpreso(segunda.salida()), EQUIPO).cliente())
                .isEqualTo("Segundo");
        assertThat(Files.readAllLines(carpetaGenerador().resolve("claves/registro-licencias.csv"))).hasSize(3);
    }

    @Test
    void generaVariasLicenciasEnUnaMismaEjecucion() throws Exception {
        Resultado resultado = ejecutar(EQUIPO + "\nUno\ns\ns\n" + "ZZZZ-YYYY-XXXX-WWWW\nDos\ns\nn\n");

        assertThat(resultado.salida().split("CÓDIGO DE ACTIVACIÓN", -1)).hasSize(3);
        assertThat(Files.readAllLines(carpetaGenerador().resolve("claves/registro-licencias.csv"))).hasSize(3);
    }

    @Test
    void vuelveAPedirUnCodigoDeEquipoInvalidoYNoGeneraSiNoSeConfirma() throws Exception {
        Resultado resultado = ejecutar("asd123\n" + EQUIPO + "\n\nAna\nn\nn\n");

        assertThat(resultado.salida()).contains("Código inválido", "El nombre no puede estar vacío",
                "No se generó la licencia");
        assertThat(carpetaGenerador().resolve("licencias-emitidas")).doesNotExist();
    }

    @Test
    void noReemplazaClavesSiFaltaUnaDeLasDos() throws Exception {
        ejecutar(EQUIPO + "\nAna\nn\nn\n");
        Files.delete(carpetaGenerador().resolve("claves/clave-publica.pem"));
        String clavePrivada = Files.readString(carpetaGenerador().resolve("claves/clave-privada.pem"));

        Resultado resultado = ejecutar(EQUIPO + "\nAna\ns\nn\n");

        assertThat(resultado.codigoSalida()).isNotZero();
        assertThat(resultado.salida()).contains("No se crean claves nuevas");
        assertThat(Files.readString(carpetaGenerador().resolve("claves/clave-privada.pem"))).isEqualTo(clavePrivada);
    }

    @Test
    void elCodigoDeEquipoDelGeneradorUsaElMismoAlfabetoQueLaApp() throws IOException {
        String fuente = Files.readString(FUENTE);
        assertThat(fuente).contains("ALFABETO_EQUIPO = \"" + CodigoDeEquipo.ALFABETO + "\"");
    }
}
