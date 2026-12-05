package com.example.SistemaHistoriasClinicas.Soporte;

import com.example.SistemaHistoriasClinicas.Adjuntos.AbridorDeArchivos;
import com.example.SistemaHistoriasClinicas.Adjuntos.AlmacenamientoDeAdjuntos;
import com.example.SistemaHistoriasClinicas.Adjuntos.SelectorDeArchivos;
import com.example.SistemaHistoriasClinicas.Controllers.Ventanas;
import com.example.SistemaHistoriasClinicas.Licencias.CodigoDeEquipo;
import com.example.SistemaHistoriasClinicas.Licencias.LicenciaService;
import com.example.SistemaHistoriasClinicas.Models.Consulta;
import com.example.SistemaHistoriasClinicas.Models.DatoLaboratorio;
import com.example.SistemaHistoriasClinicas.Models.Paciente;
import com.example.SistemaHistoriasClinicas.Models.ValorDatoLaboratorio;
import com.example.SistemaHistoriasClinicas.Repositories.ArchivoAdjuntoRepository;
import com.example.SistemaHistoriasClinicas.Repositories.ConsultaRepository;
import com.example.SistemaHistoriasClinicas.Repositories.DatoLaboratorioRepository;
import com.example.SistemaHistoriasClinicas.Repositories.PacienteRepository;
import com.example.SistemaHistoriasClinicas.Repositories.ValorDatoLaboratorioRepository;
import com.example.SistemaHistoriasClinicas.Services.ConsultaService;
import com.example.SistemaHistoriasClinicas.Services.PacienteService;
import org.junit.jupiter.api.BeforeEach;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.util.FileSystemUtils;

import java.io.IOException;
import java.nio.file.Path;

import java.time.LocalDate;
import java.util.List;

/**
 * Base de todos los tests que usan Spring: levanta la aplicación contra una base
 * SQLite exclusiva de tests (ver application-test.properties) y la deja vacía antes
 * de cada test, salvo el catálogo de datos de laboratorio que se carga al iniciar.
 */
@SpringBootTest
@ActiveProfiles("test")
public abstract class PruebaConBaseDeDatos {

    @Autowired
    protected PacienteRepository pacienteRepository;

    @Autowired
    protected ConsultaRepository consultaRepository;

    @Autowired
    protected ValorDatoLaboratorioRepository valorDatoLaboratorioRepository;

    @Autowired
    protected DatoLaboratorioRepository datoLaboratorioRepository;

    @Autowired
    protected ArchivoAdjuntoRepository archivoAdjuntoRepository;

    @Autowired
    protected AlmacenamientoDeAdjuntos almacenamientoDeAdjuntos;

    @Autowired
    protected PacienteService pacienteService;

    /**
     * Simulados en todos los tests (así comparten un único contexto de Spring):
     * ningún test abre la ventana de archivos ni el navegador de verdad.
     */
    @MockitoBean
    protected SelectorDeArchivos selectorDeArchivos;

    @MockitoBean
    protected AbridorDeArchivos abridorDeArchivos;

    /** El código de equipo es fijo en los tests: FirmadorDePrueba.EQUIPO. */
    @MockitoBean
    protected CodigoDeEquipo codigoDeEquipo;

    @Autowired
    protected LicenciaService licenciaService;

    @Autowired
    protected ConsultaService consultaService;

    @BeforeEach
    void limpiarBaseDeDatos() throws IOException {
        archivoAdjuntoRepository.deleteAllInBatch();
        valorDatoLaboratorioRepository.deleteAllInBatch();
        consultaRepository.deleteAllInBatch();
        pacienteRepository.deleteAllInBatch();
        FileSystemUtils.deleteRecursively(almacenamientoDeAdjuntos.getCarpetaBase());

        java.nio.file.Files.deleteIfExists(licenciaService.getArchivoLicencia());
        Ventanas.setLicenciatario(null);
        org.mockito.Mockito.when(codigoDeEquipo.obtener()).thenReturn(FirmadorDePrueba.EQUIPO);
    }

    protected Path carpetaDeAdjuntos() {
        return almacenamientoDeAdjuntos.getCarpetaBase();
    }

    protected Paciente crearPaciente(String documento) {
        return crearPaciente("Juan", "Pérez", documento);
    }

    protected Paciente crearPaciente(String nombre, String apellido, String documento) {
        Paciente paciente = new Paciente(
                nombre,
                apellido,
                "1155556666",
                documento,
                "AF-" + documento,
                LocalDate.of(1980, 5, 17),
                "Enalapril 10mg",
                "Camina 30 minutos"
        );
        pacienteService.almacenarNuevoPaciente(paciente);
        return recargarPaciente(documento);
    }

    /** Devuelve el paciente como lo obtiene la pantalla de inicio (con sus consultas). */
    protected Paciente recargarPaciente(String documento) {
        List<Paciente> pacientes = pacienteService.buscarPorDocumento(documento);
        if (pacientes.size() != 1) {
            throw new IllegalStateException("Se esperaba un paciente con documento " + documento);
        }
        return pacientes.get(0);
    }

    protected Consulta crearConsulta(Paciente paciente, LocalDate fecha, String datos, String diagnostico,
                                     ValorDatoLaboratorio... valores) {
        return consultaService.almacenarNuevaConsulta(
                new Consulta(paciente, datos, fecha, diagnostico),
                List.of(valores)
        );
    }

    protected DatoLaboratorio dato(String nombre) {
        return datoLaboratorioRepository.findAll().stream()
                .filter(dato -> nombre.equals(dato.getNombre()))
                .findFirst()
                .orElseThrow(() -> new IllegalArgumentException("No existe el dato " + nombre));
    }

    protected ValorDatoLaboratorio valor(String nombreDato, double numero) {
        ValorDatoLaboratorio valor = new ValorDatoLaboratorio();
        valor.setDatoLaboratorio(dato(nombreDato));
        valor.setValor(numero);
        valor.setValorIngresado(String.valueOf(numero));
        return valor;
    }
}
